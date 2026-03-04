package com.lge.winx.biz.freezing.api.dto.req;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DeadlineSettingManualReq {

    @Schema(description = "마감 설정 연도", example = "2024", required = true)
    @NotBlank(message = "마감 설정 연도는 필수입니다.")
    private String year;

    @Schema(description = "마감 설정 월", example = "10", required = true)
    @NotBlank(message = "마감 설정 월은 필수입니다.")
    private String month;

    @Schema(description = "마감 설정 일시", example = "2024-10-25T18:00:00", required = true)
    @NotNull(message = "마감 설정 일시는 필수입니다.")
    private LocalDateTime deadlineDatetime;

    @Schema(description = "마감 설정 시간 (HH:mm 포맷)", example = "18:00", required = true)
    @NotBlank(message = "마감 설정 시간은 필수입니다.")
    private String deadlineTime;

    @Schema(description = "노드 비즈니스 ID", example = "1", required = true)
    @NotNull(message = "노드 비즈니스 ID는 필수입니다.")
    private Long nodeBusinessId;

}
