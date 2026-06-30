package com.tasktracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tasktracker.dto.ProjectRequest;
import com.tasktracker.dto.TaskRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private Long projectId;

    @BeforeEach
    void setUp() throws Exception {
        ProjectRequest projectRequest = ProjectRequest.builder()
                .name("Controller Test Project " + System.nanoTime())
                .description("desc")
                .build();

        String response = mockMvc.perform(post("/api/projects")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(projectRequest)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        projectId = objectMapper.readTree(response).get("id").asLong();
    }

    @Test
    void createTask_validPayload_returns201() throws Exception {
        TaskRequest request = TaskRequest.builder()
                .title("Ship the feature")
                .description("Implement and deploy")
                .projectId(projectId)
                .build();

        mockMvc.perform(post("/api/tasks")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title", is("Ship the feature")))
                .andExpect(jsonPath("$.status", is("TODO")));
    }

    @Test
    void createTask_missingTitle_returns422WithFieldError() throws Exception {
        TaskRequest request = TaskRequest.builder()
                .projectId(projectId)
                .build();

        mockMvc.perform(post("/api/tasks")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    void createTask_unknownProject_returns404() throws Exception {
        TaskRequest request = TaskRequest.builder()
                .title("Orphan")
                .projectId(999_999L)
                .build();

        mockMvc.perform(post("/api/tasks")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getTask_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/api/tasks/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteTask_thenGet_returns404() throws Exception {
        TaskRequest request = TaskRequest.builder().title("To delete").projectId(projectId).build();

        String response = mockMvc.perform(post("/api/tasks")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(delete("/api/tasks/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/tasks/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void listTasks_supportsPaginationAndFiltering() throws Exception {
        for (int i = 0; i < 3; i++) {
            TaskRequest request = TaskRequest.builder()
                    .title("Task " + i)
                    .projectId(projectId)
                    .build();
            mockMvc.perform(post("/api/tasks")
                    .contentType("application/json")
                    .content(objectMapper.writeValueAsString(request)));
        }

        mockMvc.perform(get("/api/tasks")
                        .param("projectId", projectId.toString())
                        .param("status", "TODO")
                        .param("page", "0")
                        .param("size", "2")
                        .param("sortBy", "dueDate")
                        .param("sortDir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size", is(2)))
                .andExpect(jsonPath("$.content").isArray());
    }
}
