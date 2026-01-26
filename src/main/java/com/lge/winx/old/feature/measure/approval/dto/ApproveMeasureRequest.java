package com.lge.winx.old.feature.measure.approval.dto;

import lombok.Data;

@Data
public class ApproveMeasureRequest {
    private Long measureId;
    private String approverId;
    private Integer approvalStep; // 승인 단계 (IL1->IL2: 1=Controller, 2=Module Leader, 3=PMO)
    private String comment;
    private String approvalStage; // 승인 단계 (IL0->IL1, IL1->IL2, IL2->IL3, IL3->IL4)
}
