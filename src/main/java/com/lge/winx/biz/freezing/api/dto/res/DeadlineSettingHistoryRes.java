package com.lge.winx.biz.freezing.api.dto.res;

import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting.SettingType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DeadlineSettingHistoryRes {
    @Schema(description = "설정 ID")
    private Long id;

    @Schema(description = "마감일시 표기 (ex: 매월 25일 18:00 또는 2024-10-31 18:00)")
    private String deadlineDisplay;

    @Schema(description = "설정 방식 (AUTO/MANUAL)")
    private SettingType settingType;

    @Schema(description = "상태 (진행중/마감)")
    private String status;

    @Schema(description = "등록일시")
    private LocalDateTime registeredDate;

    @Schema(description = "등록자명")
    private String registererName;

    @Schema(description = "등록자 직급")
    private String registererPosition;
}
