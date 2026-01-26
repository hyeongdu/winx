package com.lge.winx.old.feature.commoncode.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommonCodeDto {
    private Integer id;
    private String type; // cost-centers, frequency, etc.
    private String code;
    private String name;
    private String nameEn; // 영문명 (potential-accounts 등에서 사용)
    private Integer sortOrder;
    private Boolean useYn;
    private LocalDateTime registeredDate;
    private LocalDateTime modifiedDate;
    private Integer parentId; // 계층 구조용 (potential-accounts에서만 사용)
}
