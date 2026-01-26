package com.lge.winx.old.feature.measure.process.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateMeasureRequest {
    private String legalEntityName;
    private String costCenterName;
    private Integer gateLevel; // 승인요청 시 gateLevel 변경용
    private String measureOwner; // Measure Owner 업데이트용
    private Integer measureTypeId; // Measure Type 업데이트용
    private String pmo; // PMO (승인자) 업데이트용
    private String controller; // Controller (승인자) 업데이트용
    private String moduleLeader; // Module Leader (module_leader 컬럼) 업데이트용
    private String approverId; // 승인자 ID (승인 이력 저장용)
    private String comment; // 승인신청 시 Comment
    private String name; // Measure Name 업데이트용
    private String description; // Measure Description 업데이트용

    // 계층 구조 변경용
    private Long moduleId;
    private Long workstreamId;
    private Long projectId;
    private Long initiativeId;

    // OH Account ID 업데이트용
    private Integer ohAccountId;

    // Frequency 업데이트용 (VARCHAR: "Once", "Continuous")
    private String frequency;

    // Included In Financial Planning 업데이트용
    private String includedInFinancialPlanning;

    // Documentation of Assumptions (Measurement Method) 업데이트용
    private String documentationOfAssumptions;
}
