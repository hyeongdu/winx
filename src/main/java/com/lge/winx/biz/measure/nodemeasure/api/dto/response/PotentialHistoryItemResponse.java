package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import com.lge.winx.common.api.dto.ComCodeResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "실행 Potential 수정 이력 응답 DTO")
public class PotentialHistoryItemResponse {

    @Schema(description = "히스토리Id (동일 버전에 헤더가 여러 건이면 null — 각 행은 accountCodes[].historyId 참고)")
    private Long historyId;

    @Schema(description = "버전")
    private Integer version;

    @Schema(description = "관리 차수")
    private Integer trackingId;

    @Schema(description = "계정 코드")
    private String measureAccountCode;

    @Schema(description = "계정 명")
    private String measureAccountName;

    @Schema(description = "수정 유형 (최초등록, 수정 등)")
    private ComCodeResponse potentialChangeType;

    @Schema(description = "수정 일시")
    private LocalDateTime modifiedAt;

    @Schema(description = "수정자 이름 (회원명)")
    private String modifiedBy;

    @Schema(description = "통화 코드")
    private String currency;

    @Schema(description = "연도별 변경 요약 목록")
    private List<PotentialDetailSummaryResponse> details;

    @Schema(description = "계정 코드 변경 목록")
    private List<AccountCodeItem> accountCodes;

    @Getter
    @Builder
    @Schema(description = "버전 내 개별 이력 헤더(연도·금액 스냅샷 단위) 요약")
    public static class AccountCodeItem {
        @Schema(description = "이 이력 헤더 PK (measure_potential_history.id)")
        private Long historyId;
        @Schema(description = "실행 Potential ID")
        private Long measurePotentialId;
        @Schema(description = "해당 헤더에 detail_history가 1건일 때만 연도. 여러 연도가 한 헤더에 묶이면 null (상세 API 참고)")
        private Integer year;
        @Schema(description = "계정 명")
        private String accountName;
        @Schema(description = "해당 스냅샷에서 금액·계정 등 무엇이든 변경된 경우 true (헤더 is_changed)")
        private Boolean isChanged;
    }
}
