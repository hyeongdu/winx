package com.lge.winx.biz.measure.actfcsnap.api;

import com.lge.winx.biz.measure.actfcsnap.application.port.MeasureAnnualForecastSnapshotDeleteUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Annual Forecast 스냅샷 명령 API (로컬/테스트용 삭제 등).
 */
@Slf4j
@RestController
@RequestMapping("/v2/measure/annual-forecast-snapshots")
@RequiredArgsConstructor
@Tag(name = "V2 Annual Forecast Snapshot Command", description = "Annual Forecast 스냅샷 명령 API")
public class MeasureAnnualForecastSnapshotCommandController {

    private final MeasureAnnualForecastSnapshotDeleteUseCase measureAnnualForecastSnapshotDeleteUseCase;

    @Operation(
            summary = "Annual Forecast 스냅샷 삭제 (테스트용)",
            description = "businessId / captureYear / captureMonth / targetYear(=captureYear) 조건에 해당하는 스냅샷 행을 삭제한다. "
                    + "운영 반복 호출에 쓰이지 않도록 주의한다.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @DeleteMapping
    @Hidden
    public BaseResDto<Void> deleteSnapshot(
            @RequestParam Long businessId,
            @RequestParam Integer captureYear,
            @RequestParam Integer captureMonth) {
        log.info(
                "[AnnualForecastSnapshot] API DELETE /v2/measure/annual-forecast-snapshots businessId={}, captureYear={}, captureMonth={}",
                businessId, captureYear, captureMonth);
        measureAnnualForecastSnapshotDeleteUseCase.delete(businessId, captureYear, captureMonth);
        return BaseResDto.success();
    }
}
