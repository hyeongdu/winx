package com.lge.winx.biz.measure.massupload.application;

import com.lge.winx.biz.measure.massupload.api.dto.MassUploadResponseDto;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadApplyResult;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadParseResult;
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

        // 파싱·검증 및 응답 DTO 생성 (파싱 에러 시 notApplied, 정상 시 검증 결과 기반 응답)
        MassUploadResponseDto data = parseAndBuildResponse(file, businessId);

        // DB 저장: mass_upload 테이블에 응답 JSON 저장
        String responseJson = massUploadResponseSerializer.toJson(data);
        MassUpload entity = MassUpload.of(businessId, fileName, responseJson, regId, regDtm);
        massUploadCommandPort.save(entity);

        // 시스템 로그: Mass Upload 업로드 액션 기록
        massUploadSystemLogUseCase.save(businessId, originalName != null ? originalName : MassUploadConstants.DEFAULT_FILE_NAME);

        return data;
    }

    /** 요청 컨텍스트에서 등록자 ID 조회. 없으면 상수 기본값 반환. */
    private String resolveRegId() {
        String id = ContextInfoUtil.getContextMemberNoToString();
        return (id != null && !id.isBlank()) ? id : MassUploadConstants.DEFAULT_REG_ID;
    }

    /**
     * 엑셀 스트림 파싱 후 검증·응답 DTO 생성.
     * 파싱 에러 있으면 notApplied 응답, 없으면 Map 구성 → 검증 → 검증 결과로 응답 생성.
     */
    private MassUploadResponseDto parseAndBuildResponse(MultipartFile file, Long businessId) {
        try {
            MassUploadParseResult parseResult = massUploadExcelParser.parse(file.getInputStream());

            if (parseResult.hasParseErrors()) {
                return massUploadResponseBuilder.buildWithParseErrors(parseResult.getParseErrors());
            }

            Map<String, MeasureTaskPotentialDto> map = massUploadMapBuilder.buildMap(parseResult);
            var validationResult = massUploadValidationService.validate(businessId, map, parseResult);
            // 적용: 검증 통과 건만 DB 반영 (Measure / Task / Potential)
            MassUploadApplyResult applyResult = massUploadApplyService.apply(businessId, map, validationResult);
            // 신규 Measure의 mappingCode → trackingId를 applied.items에 반영
            if (applyResult.getMappingCodeToTrackingId() != null && !applyResult.getMappingCodeToTrackingId().isEmpty()) {
                validationResult.getAppliedItems().forEach(item -> {
                    if (MassUploadExcelParser.SHEET_MEASURE_UPLOAD.equals(item.getSheet())
                            && item.getMappingCode() != null && !item.getMappingCode().isBlank()
                            && (item.getTrackingId() == null || item.getTrackingId().isBlank())) {
                        String tid = applyResult.getMappingCodeToTrackingId().get(item.getMappingCode());
                        if (tid != null) {
                            item.setTrackingId(tid);
                        }
                    }
                });
            }
            return massUploadResponseBuilder.buildFromValidationResult(
                    parseResult.getTotalRows(),
                    validationResult.getAppliedItems(),
                    validationResult.getNotAppliedItems());

        } catch (Exception e) {
            String message = MassUploadErrorCode.FILE_EMPTY_OR_INVALID.getCode() + ": " + (e.getMessage() != null ? e.getMessage() : "파일 형식 오류");
            return massUploadResponseBuilder.buildWithParseErrors(List.of(message));
        }
    }
}
