package com.lge.winx.content.notice.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateNoticeRequest {

    @NotBlank
    private String title;

    @NotBlank
    private String content;

    @NotNull
    private LocalDate startDate;

    @NotNull
    private LocalDate endDate;

    /** 상태 (예: true=활성, false=비활성) */
    private boolean status;

    /** 공지 대상 사업부 ID */
    private Long businessId;

    /** 역할 권한 코드 목록 (예: ["ROLE_ADMIN", "ROLE_USER"]) */
    private List<String> roleCodes;

    /** 전체 권한 여부 (true면 roleCodes 저장 안 함) */
    private boolean isAllRole;
}
