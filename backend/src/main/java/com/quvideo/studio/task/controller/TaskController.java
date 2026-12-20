package com.quvideo.studio.task.controller;

import com.quvideo.studio.auth.UserContext;
import com.quvideo.studio.task.dto.CreateTaskRequest;
import com.quvideo.studio.task.dto.CreateTaskResponse;
import com.quvideo.studio.task.dto.TaskDetailResponse;
import com.quvideo.studio.task.dto.TaskListResponse;
import com.quvideo.studio.task.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping
    public ResponseEntity<CreateTaskResponse> createTask(@Valid @RequestBody CreateTaskRequest request) {
        Long userId = UserContext.require().id();
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(taskService.createTask(userId, request));
    }

    @GetMapping("/{taskId}")
    public TaskDetailResponse getTask(@PathVariable String taskId) {
        Long userId = UserContext.require().id();
        return taskService.getTask(userId, taskId);
    }

    @GetMapping
    public TaskListResponse listTasks() {
        Long userId = UserContext.require().id();
        return taskService.listTasks(userId);
    }
}
