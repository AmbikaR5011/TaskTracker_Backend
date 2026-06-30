-- V1__init_schema.sql
-- Task Tracker initial schema

CREATE TABLE projects (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(120)  NOT NULL,
    description  VARCHAR(500),
    created_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_projects_name UNIQUE (name)
) ENGINE=InnoDB;

CREATE TABLE tasks (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id   BIGINT        NOT NULL,
    title        VARCHAR(200)  NOT NULL,
    description  VARCHAR(2000),
    status       VARCHAR(20)   NOT NULL DEFAULT 'TODO',
    priority     VARCHAR(20)   NOT NULL DEFAULT 'MEDIUM',
    due_date     DATE,
    created_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    version      BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT fk_tasks_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT chk_tasks_status CHECK (status IN ('TODO','DOING','DONE')),
    CONSTRAINT chk_tasks_priority CHECK (priority IN ('LOW','MEDIUM','HIGH','URGENT'))
) ENGINE=InnoDB;

-- Indexes to support the list endpoint's filtering / sorting query
-- (filter by project, status, priority; sort by due_date)
CREATE INDEX idx_tasks_project_id ON tasks(project_id);
CREATE INDEX idx_tasks_status ON tasks(status);
CREATE INDEX idx_tasks_priority ON tasks(priority);
CREATE INDEX idx_tasks_due_date ON tasks(due_date);
-- Composite index supporting the common "filter by status, sort by due_date" query
CREATE INDEX idx_tasks_status_due_date ON tasks(status, due_date);

INSERT INTO projects (name, description) VALUES
    ('Website Revamp', 'Redesign and rebuild the marketing website'),
    ('Mobile App', 'Native mobile application for customers'),
    ('Internal Tools', 'Tooling used by the operations team');
