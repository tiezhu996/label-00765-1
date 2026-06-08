package com.excelimport.dto;

import lombok.Data;

import java.util.Map;

@Data
public class TaskStatsDTO {
    private Map<String, Long> statusCounts;
    private Long totalImportedRows;
    private Long totalTasks;
}
