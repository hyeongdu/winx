package com.lge.winx.biz.measure.massupload.application;

import com.lge.winx.biz.measure.massupload.api.dto.MassUploadAppliedDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadAppliedItemDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadGroupViewDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadResponseDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadSummaryDto;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadErrorCode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Mass Upload API 응답 DTO 생성 전담.
 * <p>스펙 6.1 기반 구조(summary, applied, notApplied, groupView)에 맞춰 응답 객체만 생성하며, DB/파일 등 다른 책임은 갖지 않는다.
 * {@code groupView}는 항상 채우며, 그룹이 없으면 {@link MassUploadGroupViewDto#empty()}로 동일 스키마를 유지한다.</p>
 */
@Component
public class MassUploadResponseBuilder {

    /**
     * 파싱 단계 에러 시 응답 생성. (파일 없음, 형식 오류, 시트 없음 등)
     *
     * @param parseErrorMessages 에러 메시지 목록 (각각 notApplied 1건으로 변환)
     * @return totalRows=0, applied=0, notApplied.items에 에러 건 목록
     */
    public MassUploadResponseDto buildWithParseErrors(List<String> parseErrorMessages) {
        if (parseErrorMessages == null || parseErrorMessages.isEmpty()) {
            return buildEmpty();
        }
        List<MassUploadNotAppliedItemDto> items = parseErrorMessages.stream()
                .map(msg -> {
                    MassUploadErrorCode err = resolveParseErrorCode(msg);
                    return MassUploadNotAppliedItemDto.builder()
                            .sheet("")
                            .row(null)
                            .field(null)
                            .errorCode(err.getCode())
                            .message(msg)
                            .value(null)
                            .actionHint(err.getActionHint())
                            .build();
                })
                .collect(Collectors.toList());
        return MassUploadResponseDto.builder()
                .summary(MassUploadSummaryDto.builder()
                        .totalRows(0)
                        .appliedCount(0)
                        .notAppliedCount(items.size())
                        .build())
                .applied(emptyApplied())
                .notApplied(MassUploadNotAppliedDto.builder()
                        .count(items.size())
                        .items(items)
                        .build())
                .groupView(MassUploadGroupViewDto.empty())
                .build();
    }

    /**
     * 파싱·검증 이후 적용 단계 등에서 예외가 났을 때 1건으로 요약한다.
     * <p>{@code errorCode}는 가능하면 도메인 식별용 문자열(예: {@code MEASURE_EXIST})을 넣는다.</p>
     */
    public MassUploadResponseDto buildWithProcessingFailure(int totalRows,
                                                            String errorCode,
                                                            String message,
                                                            String actionHint) {
        String code = errorCode != null && !errorCode.isBlank() ? errorCode : MassUploadErrorCode.APPLY_UNEXPECTED.getCode();
        String msg = message != null && !message.isBlank() ? message : MassUploadErrorCode.APPLY_UNEXPECTED.getDefaultMessage();
        String hint = actionHint != null && !actionHint.isBlank() ? actionHint : MassUploadErrorCode.APPLY_UNEXPECTED.getActionHint();
        MassUploadNotAppliedItemDto item = MassUploadNotAppliedItemDto.builder()
                .sheet("")
                .row(null)
                .field(null)
                .errorCode(code)
                .message(msg)
                .value(null)
                .actionHint(hint)
                .build();
        return MassUploadResponseDto.builder()
                .summary(MassUploadSummaryDto.builder()
                        .totalRows(Math.max(0, totalRows))
                        .appliedCount(0)
                        .notAppliedCount(1)
                        .build())
                .applied(emptyApplied())
                .notApplied(MassUploadNotAppliedDto.builder()
                        .count(1)
                        .items(List.of(item))
                        .build())
                .groupView(MassUploadGroupViewDto.empty())
                .build();
    }

    /**
     * Phase 1용 결과: 검증·적용 없이 행 수만 반영한 응답.
     *
     * @param totalRows 3개 시트 데이터 행 수 합계
     * @return applied=0, notApplied.count=totalRows, notApplied.items=빈 목록
     */
    public MassUploadResponseDto buildPhase1Result(int totalRows) {
        return MassUploadResponseDto.builder()
                .summary(MassUploadSummaryDto.builder()
                        .totalRows(totalRows)
                        .appliedCount(0)
                        .notAppliedCount(totalRows)
                        .build())
                .applied(emptyApplied())
                .notApplied(MassUploadNotAppliedDto.builder()
                        .count(totalRows)
                        .items(new ArrayList<>())
                        .build())
                .groupView(MassUploadGroupViewDto.empty())
                .build();
    }

    /**
     * 검증 결과로 스펙 6.1 응답 생성. (Phase 2~)
     *
     * @param totalRows       검증 대상 전체 행 수 (3개 시트 합)
     * @param appliedItems    검증 통과 건
     * @param notAppliedItems 검증 실패 건
     * @return summary + applied + notApplied
     */
    /**
     * 검증·적용 결과로 스펙 6.1 응답 + 선택적 그룹 뷰(group-v1)를 생성한다.
     *
     * @param groupView 실제 그룹 뷰; null이면 {@link MassUploadGroupViewDto#empty()}로 대체. null이 아닐 때만 미적용 상세를 {@code groupView}에만 두고 {@code notApplied.items}는 비운다(건수는 유지).
     */
    public MassUploadResponseDto buildFromValidationResult(int totalRows,
                                                           List<MassUploadAppliedItemDto> appliedItems,
                                                           List<MassUploadNotAppliedItemDto> notAppliedItems,
                                                           MassUploadGroupViewDto groupView) {
        int appliedCount = appliedItems != null ? appliedItems.size() : 0;
        int notAppliedCount = notAppliedItems != null ? notAppliedItems.size() : 0;
        MassUploadGroupViewDto resolvedGroupView = groupView != null ? groupView : MassUploadGroupViewDto.empty();
        List<MassUploadNotAppliedItemDto> notAppliedRows =
                groupView != null ? List.of() : (notAppliedItems != null ? notAppliedItems : new ArrayList<>());
        return MassUploadResponseDto.builder()
                .summary(MassUploadSummaryDto.builder()
                        .totalRows(totalRows)
                        .appliedCount(appliedCount)
                        .notAppliedCount(notAppliedCount)
                        .build())
                .applied(MassUploadAppliedDto.builder()
                        .count(appliedCount)
                        .items(appliedItems != null ? appliedItems : List.of())
                        .build())
                .notApplied(MassUploadNotAppliedDto.builder()
                        .count(notAppliedCount)
                        .items(notAppliedRows)
                        .build())
                .groupView(resolvedGroupView)
                .build();
    }

    /** 에러 메시지 없이 호출된 경우: 전부 0인 빈 응답 */
    private static MassUploadResponseDto buildEmpty() {
        return MassUploadResponseDto.builder()
                .summary(MassUploadSummaryDto.builder().totalRows(0).appliedCount(0).notAppliedCount(0).build())
                .applied(emptyApplied())
                .notApplied(MassUploadNotAppliedDto.builder().count(0).items(Collections.emptyList()).build())
                .groupView(MassUploadGroupViewDto.empty())
                .build();
    }

    /** 파싱 에러 메시지 접두어에 따라 errorCode 결정 */
    private static MassUploadErrorCode resolveParseErrorCode(String message) {
        if (message != null) {
            if (message.startsWith("NO_DATA:")) {
                return MassUploadErrorCode.NO_DATA;
            }
            if (message.startsWith("SHEET_COUNT:")) {
                return MassUploadErrorCode.SHEET_COUNT;
            }
            if (message.startsWith("SHEET_NOT_FOUND:")) {
                return MassUploadErrorCode.FILE_EMPTY_OR_INVALID;
            }
        }
        return MassUploadErrorCode.FILE_EMPTY_OR_INVALID;
    }

    /** applied 섹션 공통: count=0, items=빈 리스트 */
    private static MassUploadAppliedDto emptyApplied() {
        return MassUploadAppliedDto.builder()
                .count(0)
                .items(List.of())
                .build();
    }
}
