package com.lge.winx.biz.measure.report.api;

import com.lge.winx.biz.measure.report.api.dto.ReportPivotResponse;
import com.lge.winx.biz.measure.report.api.dto.ReportPivotSaveRequest;
import com.lge.winx.biz.measure.report.api.dto.ReportPreviewRequest;
import com.lge.winx.biz.measure.report.api.dto.ReportPreviewResponse;
import com.lge.winx.biz.measure.report.application.port.ReportPivotUseCase;
import com.lge.winx.biz.measure.report.application.port.ReportPreviewUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/v2/measure/reports")
@RequiredArgsConstructor
@Tag(name = "Report Pivot", description = "Report 즐겨찾기 및 미리보기 관리")
public class ReportPivotController {

    private final ReportPivotUseCase reportPivotUseCase;
    private final ReportPreviewUseCase reportPreviewUseCase;

    @PostMapping("/favorites")
    @Operation(summary = "Report 즐겨찾기 저장", description = "Pivot 설정 정보를 저장합니다.")
    public BaseResDto<Long> save(@Valid @RequestBody ReportPivotSaveRequest request) {
        return BaseResDto.success(reportPivotUseCase.save(request));
    }

    @PutMapping("/favorites/{id}")
    @Operation(summary = "Report 즐겨찾기 수정", description = "저장된 즐겨찾기 정보를 수정합니다.")
    public BaseResDto<Void> update(@PathVariable Long id, @Valid @RequestBody ReportPivotSaveRequest request) {
        reportPivotUseCase.update(id, request);
        return BaseResDto.success(null);
    }

    @GetMapping("/favorites")
    @Operation(summary = "Report 즐겨찾기 목록 조회", description = "사업 노드 ID별 즐겨찾기 목록을 조회합니다.")
    public BaseResDto<List<ReportPivotResponse>> getFavorites(
            @Parameter(description = "사업 노드 ID", required = true) @RequestParam Long nodeBusinessId) {
        return BaseResDto.success(reportPivotUseCase.getFavorites(nodeBusinessId));
    }

    @GetMapping("/favorites/{id}")
    @Operation(summary = "Report 즐겨찾기 상세 조회", description = "특정 즐겨찾기의 상세 설정 정보를 조회합니다.")
    public BaseResDto<ReportPivotResponse> getFavorite(@PathVariable Long id) {
        return BaseResDto.success(reportPivotUseCase.getFavorite(id));
    }

    @DeleteMapping("/favorites/{id}")
    @Operation(summary = "Report 즐겨찾기 삭제", description = "저장된 즐겨찾기를 삭제합니다.")
    public BaseResDto<Void> delete(@PathVariable Long id) {
        reportPivotUseCase.delete(id);
        return BaseResDto.success();
    }

    @Operation(summary = "Report 미리보기 데이터 조회", description = "행, 열, 필터 설정에 따른 미리보기 데이터를 조회합니다.")
    @PostMapping("/preview")
    public BaseResDto<ReportPreviewResponse> getReportPreview(@Valid @RequestBody ReportPreviewRequest request) {
        return BaseResDto.success(reportPreviewUseCase.getReportPreview(request));
    }
}
