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

    @Schema(description = "히스토리Id")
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

    @Schema(description = "연도별 변경 요약 목록")
    private List<PotentialDetailSummaryResponse> details;

    @Schema(description = "계정 코드 변경 목록")
    private List<AccountCodeItem> accountCodes;

    @Getter
    @Builder
    @Schema(description = "계정 명 및 변경 여부")
    public static class AccountCodeItem {
        @Schema(description = "계정 명")
        private String accountName;
        @Schema(description = "변경 여부")
        private Boolean isChanged;
    }
}
