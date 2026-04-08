package com.lge.winx.biz.archiving.api;

import com.lge.winx.biz.archiving.api.dto.ArchivingExcelDataResponse;
import com.lge.winx.biz.archiving.api.dto.ArchivingListRequest;
import com.lge.winx.biz.archiving.api.dto.ArchivingListResponse;
import com.lge.winx.biz.archiving.application.port.ArchivingListUseCase;
import com.lge.winx.biz.measure.actfcsnap.application.port.MeasureAnnualForecastSnapshotExistsUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Archive 조회 API Controller.
 */
@Slf4j
@RestController
@RequestMapping("/v2/measure/archiving")
@RequiredArgsConstructor
@Tag(name = "V2 Measure Archiving Query", description = "Archive 목록 조회 및 엑셀 데이터 API")
public class ArchivingQueryController {

    private final ArchivingListUseCase archivingListUseCase;
    private final MeasureAnnualForecastSnapshotExistsUseCase measureAnnualForecastSnapshotExistsUseCase;

    @Operation(
            summary = "Annual Forecast Snapshot 존재 여부 확인",
            description = "아카이브 생성 전 해당 businessId/captureYear/captureMonth 기준 snapshot 존재 여부를 확인한다.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @GetMapping("/snapshot-exists")
    public BaseResDto<Boolean> snapshotExists(
            @RequestParam Long businessId,
            @RequestParam Integer captureYear,
            @RequestParam Integer captureMonth
    ) {
        boolean exists = measureAnnualForecastSnapshotExistsUseCase.exists(businessId, captureYear, captureMonth);
        return BaseResDto.success(exists);
    }

    @Operation(
            summary = "Archive 목록 조회",
            description = "Archive 이름(keyword) 및 생성자(creator) 조건으로 필터링하고 페이징하여 목록을 반환한다.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @GetMapping
    public BaseResDto<Page<ArchivingListResponse>> getArchivingList(
            @ParameterObject @ModelAttribute ArchivingListRequest request
    ) {
        Page<ArchivingListResponse> result = archivingListUseCase.getArchivingList(request);
        return BaseResDto.success(result);
    }

    @Operation(
            summary = "Archive 상세 정보 조회",
            description = "archivingId에 해당하는 Archive 기본 메타데이터를 조회한다.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @GetMapping("/{archivingId}")
    public BaseResDto<ArchivingListResponse> getArchivingDetail(@PathVariable Long archivingId) {
        ArchivingListResponse result = archivingListUseCase.getArchivingDetail(archivingId);
        return BaseResDto.success(result);
    }

    @Operation(
            summary = "Archive 엑셀용 데이터 조회",
            description = "archivingId에 해당하는 Archive 시점의 24개월 타임라인 포함 가공 데이터를 조회한다.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @GetMapping("/{archivingId}/excel-data")
    public BaseResDto<ArchivingExcelDataResponse> getArchivingExcelData(@PathVariable Long archivingId) {
        ArchivingExcelDataResponse result = archivingListUseCase.getArchivingExcelData(archivingId);
        return BaseResDto.success(result);
    }
}
