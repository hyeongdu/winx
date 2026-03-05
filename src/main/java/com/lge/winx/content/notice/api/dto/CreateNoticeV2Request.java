package com.lge.winx.content.notice.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
public class CreateNoticeV2Request {

    @NotBlank
    private String title;

    @NotBlank
    private String content;

    @NotNull
    private LocalDate startDate;

    @NotNull
    private LocalDate endDate;

    private List<String> roleCodes;

    /** 공지 상태 (예: "ACTIVE", "INACTIVE") */
    private boolean status;

    /** 공지 대상 목록 (예: ["PMO", "OWNER"]) */
    private List<String> targetAudiences;
}
