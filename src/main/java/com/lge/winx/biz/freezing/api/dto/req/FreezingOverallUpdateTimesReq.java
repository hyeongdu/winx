package com.lge.winx.biz.freezing.api.dto.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class FreezingOverallUpdateTimesReq {

    @NotNull(message = "시작일시는 필수입니다.")
    @Schema(description = "Freezing 시작일시", example = "2026-02-27T17:50:00")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Seoul")
    private LocalDateTime startDate;

    @NotNull(message = "종료일시는 필수입니다.")
    @Schema(description = "Freezing 종료일시", example = "2026-02-27T19:03:00")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Seoul")
    private LocalDateTime endDate;

    @Schema(description = "노드 비즈니스 ID", example = "1", required = true)
    @NotNull(message = "노드 비즈니스 ID는 필수입니다.")
    private Long nodeBusinessId;

}
