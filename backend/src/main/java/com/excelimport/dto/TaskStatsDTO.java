package com.excelimport.dto;

import lombok.Data;

@Data
public class TaskStatsDTO {
    private Long totalTasks;
    private Long pendingCount;
    private Long runningCount;
    private Long completedCount;
    private Long failedCount;
    private Long cancelledCount;
    private Long totalImportedRows;
}
