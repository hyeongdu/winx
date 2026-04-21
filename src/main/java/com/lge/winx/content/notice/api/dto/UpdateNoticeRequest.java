package com.lge.winx.content.notice.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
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

    @Schema(description = "유지할 기존 첨부파일 목록 (포함되지 않은 첨부파일은 삭제됨)")
    private List<NoticeAttachmentResponse> attachments;

}
