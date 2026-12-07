package com.mypay.statistics_service.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PersonalProductivityResponse {
    private String employeeId;
    private String role;
    private long todayTasks;
    private long yesterdayTasks;
    private double growthPercent;
    private String growthNote;
    private long totalTasksAllTime;
    private List<RecentTaskItem> recentTasks;
    private List<Double> taskHistory7Days; // 7-day sparkline of productivity tasks

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecentTaskItem {
        private String id;
        private String actionType;
        private String referenceId;
        private LocalDateTime actionDate;
    }
}
