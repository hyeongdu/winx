package com.lge.winx.old.feature.dashboard.dto;

import lombok.Data;

@Data
public class DashboardKpiDto {
    // Card 1: Total Measures by Status
    private long totalMeasures;
    private long il1Count; // Status 1
    private long il2Count; // Status 2
    private long il3Count; // Status 3
    private long il4Count; // Status 4

    // Card 2: My Measures
    private long myMeasuresCount;

    // Card 3: My Approvals (Requests)
    private long myApprovedCount; // 승인 완료 (e.g. Status 4 or accumulated approvals)
    private long myTotalRequestCount; // 총 승인 요청 (e.g. Status >= 1)
}
