package com.excelimport.dto;

import lombok.Data;

@Data
public class TaskStatsDTO {
    private Long totalTasks;
    private Long pendingTasks;
    private Long runningTasks;
    private Long completedTasks;
    private Long failedTasks;
    private Long cancelledTasks;
    private Long totalImportedRows;
}
