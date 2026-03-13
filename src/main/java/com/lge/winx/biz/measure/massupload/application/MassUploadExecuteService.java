package com.lge.winx.biz.measure.massupload.application;

import com.lge.winx.biz.measure.massupload.api.dto.MassUploadAppliedItemDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadResponseDto;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadApplyResult;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadParseResult;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadValidationResult;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadExcelParser;
import com.lge.winx.biz.measure.massupload.application.port.MassUploadExecuteUseCase;
import com.lge.winx.biz.measure.massupload.application.validate.MassUploadValidationService;
import com.lge.winx.biz.measure.massupload.application.port.MassUploadResponseSerializer;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadMapBuilder;
import com.lge.winx.biz.measure.massupload.persistence.entity.MassUpload;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadCommandPort;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadConstants;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadErrorCode;
import com.lge.winx.biz.syslog.application.port.MassUploadSystemLogUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Mass Upload 실행 오케스트레이션.
 * <p>처리 순서: 파싱 → Map 구성 → 검증(Phase 2~) → 적용(Phase 3~) → 응답 JSON 생성 → mass_upload 저장 및 시스템 로그 → 동일 응답 반환.</p>
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MassUploadExecuteService implements MassUploadExecuteUseCase {

    private final MassUploadExcelParser massUploadExcelParser;
    private final MassUploadMapBuilder massUploadMapBuilder;
    private final MassUploadValidationService massUploadValidationService;
    private final MassUploadApplyService massUploadApplyService;
    private final MassUploadResponseBuilder massUploadResponseBuilder;
    private final MassUploadFileNameGenerator massUploadFileNameGenerator;
    private final MassUploadResponseSerializer massUploadResponseSerializer;
    private final MassUploadCommandPort massUploadCommandPort;
    private final MassUploadSystemLogUseCase massUploadSystemLogUseCase;

    /**
     * 엑셀 업로드 1건 실행.
     *
     * @param file       업로드 엑셀 파일
     * @param businessId node_business_id (사업 식별자)
     * @return 스펙 6.1 응답 (summary, applied, notApplied). mass_upload.response에 저장한 값과 동일
     */
    @Override
    public MassUploadResponseDto execute(MultipartFile file, Long businessId) {
        String regId = resolveRegId();
        LocalDateTime regDtm = AppClock.nowDateTime();
        String originalName = file.getOriginalFilename();
        String fileName = massUploadFileNameGenerator.generate(originalName, regDtm);

        MassUploadResponseDto data = runParseValidateAndApply(file, businessId);
        saveResponseToMassUploadTable(businessId, fileName, data, regId, regDtm);
        massUploadSystemLogUseCase.save(businessId, originalName != null ? originalName : MassUploadConstants.DEFAULT_FILE_NAME);

        return data;
    }

    /** mass_upload 테이블에 응답 JSON만 저장 (파싱한 Measure/Task/Potential 반영은 Apply 단계에서 이미 완료됨). */
    private void saveResponseToMassUploadTable(Long businessId, String fileName, MassUploadResponseDto data, String regId, LocalDateTime regDtm) {
        String responseJson = massUploadResponseSerializer.toJson(data);
        MassUpload entity = MassUpload.of(businessId, fileName, responseJson, regId, regDtm);
        massUploadCommandPort.save(entity);
    }

    /**
     * 파싱 → Map 구성 → 검증(전체) → 적용(검증 통과 건만 DB 반영) → 응답 DTO 생성.
     * 파싱 에러 또는 예외 시 에러 전용 응답 반환.
     */
    private MassUploadResponseDto runParseValidateAndApply(MultipartFile file, Long businessId) {
        try {
            MassUploadParseResult parseResult = stepParse(file);
            if (parseResult.hasParseErrors()) {
                return massUploadResponseBuilder.buildWithParseErrors(parseResult.getParseErrors());
            }

            Map<String, MeasureTaskPotentialDto> map = stepBuildMap(parseResult);
            MassUploadValidationResult validationResult = stepValidate(businessId, map, parseResult);
            MassUploadApplyResult applyResult = stepApply(businessId, map, validationResult);

            enrichAppliedWithNewTrackingIds(validationResult.getAppliedItems(), applyResult.getMappingCodeToTrackingId());
            return massUploadResponseBuilder.buildFromValidationResult(
                    parseResult.getTotalRows(),
                    validationResult.getAppliedItems(),
                    validationResult.getNotAppliedItems());
        } catch (Exception e) {
            String message = MassUploadErrorCode.FILE_EMPTY_OR_INVALID.getCode() + ": " + (e.getMessage() != null ? e.getMessage() : "파일 형식 오류");
            return massUploadResponseBuilder.buildWithParseErrors(List.of(message));
        }
    }

    /** 1단계: 엑셀 스트림 파싱. */
    private MassUploadParseResult stepParse(MultipartFile file) throws Exception {
        return massUploadExcelParser.parse(file.getInputStream());
    }

    /** 2단계: 파싱 결과를 Measure 키 기준 Map으로 구성. */
    private Map<String, MeasureTaskPotentialDto> stepBuildMap(MassUploadParseResult parseResult) {
        return massUploadMapBuilder.buildMap(parseResult);
    }

    /** 3단계: 전체 검증. DB 반영 없이 applied/notApplied 목록만 산출. */
    private MassUploadValidationResult stepValidate(Long businessId, Map<String, MeasureTaskPotentialDto> map, MassUploadParseResult parseResult) {
        return massUploadValidationService.validate(businessId, map, parseResult);
    }

    /** 4단계: 검증 통과 건만 node_measure / measure_task / measure_potential 등에 반영. */
    private MassUploadApplyResult stepApply(Long businessId, Map<String, MeasureTaskPotentialDto> map, MassUploadValidationResult validationResult) {
        return massUploadApplyService.apply(businessId, map, validationResult);
    }

    /** 신규 생성된 Measure의 mappingCode → trackingId를 applied 항목에 채워 넣음. */
    private void enrichAppliedWithNewTrackingIds(List<MassUploadAppliedItemDto> appliedItems, Map<String, String> mappingCodeToTrackingId) {
        if (mappingCodeToTrackingId == null || mappingCodeToTrackingId.isEmpty()) {
            return;
        }
        appliedItems.forEach(item -> {
            if (MassUploadExcelParser.SHEET_MEASURE_UPLOAD.equals(item.getSheet())
                    && item.getMappingCode() != null && !item.getMappingCode().isBlank()
                    && (item.getTrackingId() == null || item.getTrackingId().isBlank())) {
                String tid = mappingCodeToTrackingId.get(item.getMappingCode());
                if (tid != null) {
                    item.setTrackingId(tid);
                }
            }
        });
    }

    private String resolveRegId() {
        String id = ContextInfoUtil.getContextMemberNoToString();
        return (id != null && !id.isBlank()) ? id : MassUploadConstants.DEFAULT_REG_ID;
    }
}
