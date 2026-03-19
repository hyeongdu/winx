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
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MassUploadExecuteService implements MassUploadExecuteUseCase {

    private final MassUploadExcelParser massUploadExcelParser;
    private final MassUploadMapBuilder massUploadMapBuilder;
    private final MassUploadValidationService massUploadValidationService;
    private final MassUploadApplyExecutor massUploadApplyExecutor;
    private final MassUploadResponseBuilder massUploadResponseBuilder;
    private final MassUploadFileNameGenerator massUploadFileNameGenerator;
    private final MassUploadResponseSerializer massUploadResponseSerializer;
    private final MassUploadCommandPort massUploadCommandPort;
    private final MassUploadSystemLogUseCase massUploadSystemLogUseCase;

    /**
     * 엑셀 대량 업로드 1건을 끝까지 처리한다.
     * <p><b>처리 순서</b></p>
     * <ol>
     *   <li>파싱 → 검증 → 적용(검증 통과 행만 DB 반영) 후 API 응답용 {@link MassUploadResponseDto} 생성</li>
     *   <li>동일 응답을 JSON으로 직렬화하여 {@code mass_upload} 행 저장(파일명·등록자·등록시각 포함)</li>
     *   <li>시스템 로그에 원본 파일명 기록</li>
     * </ol>
     * <p>반환값은 2번에서 {@code response} 컬럼에 넣은 내용과 동일하다(스펙 6.1: summary, applied, notApplied).</p>
     *
     * @param file       업로드 엑셀 파일
     * @param businessId 사업 식별자 ({@code node_business_id})
     * @return 스펙 6.1 형식 응답. DB 적용 결과·파싱/검증 오류가 모두 이 DTO에 반영됨
     */
    @Override
    public MassUploadResponseDto execute(MultipartFile file, Long businessId) {
        // mass_upload 메타: 등록자·시각(AppClock), 저장용 파일명(원본명+시각 기반 생성)
        String regId = resolveRegId();
        LocalDateTime regDtm = AppClock.nowDateTime();
        String originalName = file.getOriginalFilename();
        String fileName = massUploadFileNameGenerator.generate(originalName, regDtm);

        // 파싱/검증/적용까지 완료된 응답(실패 시에도 오류 요약 형태의 DTO)
        MassUploadResponseDto data = runParseValidateAndApply(file, businessId);
        saveResponseToMassUploadTable(businessId, fileName, data, regId, regDtm);
        // 업로드 이력 추적용(응답 본문과 무관)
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
        MassUploadValidationResult validationResult = null;
        MassUploadParseResult parseResult = null;
        try {
            // 1) 파일을 파싱해 "행 단위 원천 데이터 + 파싱 오류"를 확보한다.
            //    파싱 오류는 DB 반영/검증을 진행해도 의미가 없으므로 즉시 종료한다(응답은 parseErrors 형태).
            parseResult = stepParse(file);
            if (parseResult.hasParseErrors()) {
                log.warn("[MassUpload] parse errors | businessId={} errors={}", businessId, parseResult.getParseErrors());
                return massUploadResponseBuilder.buildWithParseErrors(parseResult.getParseErrors());
            }

            // 2) 이후 단계(검증/적용)에서 빠르게 조회·매핑할 수 있도록, 파싱 결과를 Measure 키 기준 Map으로 구성한다.
            Map<String, MeasureTaskPotentialDto> map = stepBuildMap(parseResult);

            // 3) 검증 단계는 "적용 가능(applied) / 불가(notApplied)"를 구분만 하고 실제 DB 반영은 하지 않는다.
            //    적용은 별도 단계에서(새 트랜잭션) 수행한다.
            validationResult = stepValidate(businessId, map, parseResult);
            int appliedCount = validationResult.getAppliedItems() != null ? validationResult.getAppliedItems().size() : 0;
            int notAppliedCount = validationResult.getNotAppliedItems() != null ? validationResult.getNotAppliedItems().size() : 0;
            log.info("[MassUpload] validate done | businessId={} applied={} notApplied={} totalRows={}",
                    businessId, appliedCount, notAppliedCount, parseResult.getTotalRows());

            // 4) 검증 통과 건만 DB에 반영한다. (구현상 새 트랜잭션에서 실행)
            MassUploadApplyResult applyResult = stepApply(businessId, map, validationResult);

            // 5) 신규 생성된 Measure의 trackingId 등 "적용 후에야 확정되는 값"을 응답 applied 항목에 보강한다.
            enrichAppliedWithNewTrackingIds(validationResult.getAppliedItems(), applyResult.getMappingCodeToTrackingId());
            return massUploadResponseBuilder.buildFromValidationResult(
                    parseResult.getTotalRows(),
                    validationResult.getAppliedItems(),
                    validationResult.getNotAppliedItems());
        } catch (Exception e) {
            // 예외는 "업로드 실패"로 취급하되, API 응답 스펙(6.1)을 유지하기 위해 parseErrors 형태로 내려준다.
            // 또한 장애 분석을 위해 현재까지의 진행 상황(총 행 수/적용·미적용 건수)을 함께 로그로 남긴다.
            log.error("[MassUpload] apply or earlier step failed | businessId={} appliedCount={} notAppliedCount={} totalRows={}",
                    businessId,
                    validationResult != null && validationResult.getAppliedItems() != null ? validationResult.getAppliedItems().size() : null,
                    validationResult != null && validationResult.getNotAppliedItems() != null ? validationResult.getNotAppliedItems().size() : null,
                    parseResult != null ? parseResult.getTotalRows() : null);
            log.error("[MassUpload] exception type={} message={}", e.getClass().getName(), e.getMessage(), e);
            if (e.getCause() != null) {
                log.error("[MassUpload] cause type={} message={}", e.getCause().getClass().getName(), e.getCause().getMessage(), e.getCause());
            }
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

    /** 4단계: 검증 통과 건만 별도 트랜잭션으로 반영. Apply 예외 시 바깥 트랜잭션은 커밋 가능. */
    private MassUploadApplyResult stepApply(Long businessId, Map<String, MeasureTaskPotentialDto> map, MassUploadValidationResult validationResult) {
        return massUploadApplyExecutor.runInNewTransaction(businessId, map, validationResult);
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
