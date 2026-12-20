package com.quvideo.studio.task.dto;

import java.util.List;

public class TaskListResponse {

    private final List<TaskSummaryResponse> items;

    public TaskListResponse(List<TaskSummaryResponse> items) {
        this.items = items;
    }

    public List<TaskSummaryResponse> getItems() {
        return items;
    }
}
