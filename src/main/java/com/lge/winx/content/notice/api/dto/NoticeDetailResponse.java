package com.lge.winx.content.notice.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "공지사항 상세 응답")
public class NoticeDetailResponse {

    @Schema(description = "공지사항 ID", example = "1")
    private Long id;

    @Schema(description = "사업부 ID", example = "1")
    private Long businessId;

    @Schema(description = "제목", example = "시스템 점검 안내")
    private String title;

    @Schema(description = "내용")
    private String content;

    @Schema(description = "시작일", example = "2026-03-01")
    private LocalDate startDate;

    @Schema(description = "종료일", example = "2026-03-31")
    private LocalDate endDate;

    @Schema(description = "활성 여부", example = "true")
    private Boolean isActive;

    @Schema(description = "역할 코드 목록 (전체 역할인 경우 [\"999\"])", example = "[\"ROLE_ADMIN\", \"ROLE_USER\"]")
    private List<String> roleCodes;

    @Schema(description = "작성자 이름 (없으면 ID)")
    private String regName;

    @Schema(description = "등록일")
    private LocalDateTime regDtm;

    @Schema(description = "첨부파일 목록")
    private List<NoticeAttachmentResponse> attachments;
}
