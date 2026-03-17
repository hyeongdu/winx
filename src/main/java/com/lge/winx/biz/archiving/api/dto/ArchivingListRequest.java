package com.lge.winx.biz.archiving.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Archive 목록 조회 요청 DTO.
 */
@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Archive 목록 조회 요청")
public class ArchivingListRequest {

    @NotNull(message = "nodeBusinessId는 필수입니다.")
    @Schema(description = "Node Business ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeBusinessId;

    @Schema(description = "Archive 이름 검색 키워드", example = "2024년")
    private String keyword;

    @Schema(description = "생성자 검색", example = "홍길동")
    private String creator;

    @Schema(description = "페이지 번호 (0부터 시작)", example = "0", defaultValue = "0")
    private Integer page = 0;

    @Schema(description = "페이지 크기", example = "10", defaultValue = "10")
    private Integer size = 10;
}
