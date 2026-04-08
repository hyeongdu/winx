package com.lge.winx.biz.freezing.api.dto.res;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FreezingOverallHistoryRes {

    @Schema(description = "번호 (일련번호)")
    private Long id;

    @Schema(description = "상태 (예정, 진행 중, 일시정지, 종료됨)")
    private String status;

    @Schema(description = "시작일시")
    private LocalDateTime startDate;

    @Schema(description = "종료일시")
    private LocalDateTime endDate;

    @Schema(description = "일시정지 여부 (화면의 '아니오' 또는 일시정지 일시)")
    private String pausedStatus;

    @Schema(description = "변경일시 (최종 변경일시)")
    private LocalDateTime updatedDate;

    @Schema(description = "변경자 (수정자 또는 등록자)")
    private String updaterName;

    @Schema(description = "변경자 직급")
    private String updaterPosition;

    @Schema(description = "수정 버튼 활성화 여부")
    private Boolean canEdit;

    @Schema(description = "임시해제/재개 버튼 활성화 여부")
    private Boolean canPauseOrResume;

    @Schema(description = "종료 버튼 활성화 여부")
    private Boolean canTerminate;

    @Schema(description = "현재 재개 상태인지 식별하는 플래그 (임시해제 버튼 이름 결정을 위함)")
    private Boolean isPaused;
}
