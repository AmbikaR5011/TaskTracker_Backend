package com.tasktracker.service;

import com.tasktracker.dto.ProjectRequest;
import com.tasktracker.dto.TaskRequest;
import com.tasktracker.dto.TaskResponse;
import com.tasktracker.entity.TaskPriority;
import com.tasktracker.entity.TaskStatus;
import com.tasktracker.exception.ResourceNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class TaskServiceTest {

    @Autowired
    private TaskService taskService;

    @Autowired
    private ProjectService projectService;

    private Long projectId;

    @BeforeEach
    void setUp() {
        var project = projectService.createProject(
                ProjectRequest.builder().name("Test Project " + System.nanoTime()).description("for tests").build());
        projectId = project.getId();
    }

    @Test
    void createTask_persistsWithDefaults() {
        TaskRequest request = TaskRequest.builder()
                .title("Write tests")
                .projectId(projectId)
                .dueDate(LocalDate.now().plusDays(3))
                .build();

        TaskResponse created = taskService.createTask(request);

        assertThat(created.getId()).isNotNull();
        assertThat(created.getStatus()).isEqualTo(TaskStatus.TODO);
        assertThat(created.getPriority()).isEqualTo(TaskPriority.MEDIUM);
        assertThat(created.getProjectId()).isEqualTo(projectId);
    }

    @Test
    void getTask_unknownId_throwsNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> taskService.getTask(999_999L));
    }

    @Test
    void updateTask_changesFields() {
        TaskResponse created = taskService.createTask(
                TaskRequest.builder().title("Initial title").projectId(projectId).build());

        TaskResponse updated = taskService.updateTask(created.getId(),
                TaskRequest.builder()
                        .title("Updated title")
                        .status(TaskStatus.DOING)
                        .priority(TaskPriority.HIGH)
                        .projectId(projectId)
                        .build());

        assertThat(updated.getTitle()).isEqualTo("Updated title");
        assertThat(updated.getStatus()).isEqualTo(TaskStatus.DOING);
        assertThat(updated.getPriority()).isEqualTo(TaskPriority.HIGH);
    }

    @Test
    void updateStatus_marksTaskDone() {
        TaskResponse created = taskService.createTask(
                TaskRequest.builder().title("Finish me").projectId(projectId).build());

        TaskResponse done = taskService.updateStatus(created.getId(), TaskStatus.DONE);

        assertThat(done.getStatus()).isEqualTo(TaskStatus.DONE);
    }

    @Test
    void deleteTask_removesIt() {
        TaskResponse created = taskService.createTask(
                TaskRequest.builder().title("Delete me").projectId(projectId).build());

        taskService.deleteTask(created.getId());

        assertThrows(ResourceNotFoundException.class, () -> taskService.getTask(created.getId()));
    }

    @Test
    void createTask_unknownProject_throwsNotFound() {
        TaskRequest request = TaskRequest.builder().title("Orphan task").projectId(999_999L).build();
        assertThrows(ResourceNotFoundException.class, () -> taskService.createTask(request));
    }

    @Test
    void listTasks_filtersByStatusAndSortsByDueDate() {
        taskService.createTask(TaskRequest.builder().title("A").projectId(projectId)
                .status(TaskStatus.TODO).dueDate(LocalDate.now().plusDays(5)).build());
        taskService.createTask(TaskRequest.builder().title("B").projectId(projectId)
                .status(TaskStatus.TODO).dueDate(LocalDate.now().plusDays(1)).build());
        taskService.createTask(TaskRequest.builder().title("C").projectId(projectId)
                .status(TaskStatus.DONE).dueDate(LocalDate.now().plusDays(2)).build());

        var page = taskService.listTasks(TaskStatus.TODO, null, projectId, null, null,
                PageRequest.of(0, 10, org.springframework.data.domain.Sort.by("dueDate").ascending()));

        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getContent().get(0).getTitle()).isEqualTo("B");
        assertThat(page.getContent().get(1).getTitle()).isEqualTo("A");
    }
}
