package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import com.lge.winx.common.enums.ComTaskStatusCode;

import java.util.Optional;

/**
 * Mass Upload Task 시트 — 행 파싱만. 저장은 {@link MassUploadMeasureTaskSaveService}.
 */
final class MassUploadTaskApplyShared {

    private MassUploadTaskApplyShared() {
    }

    static Optional<MassUploadTaskSheetParsedRow> parseIl1Row(TaskUploadRowDto row) {
        Integer trackingId = MassUploadApplyCellSupport.parseInteger(
                MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.TASK_TRACKING_ID));
        if (trackingId == null) {
            return Optional.empty();
        }
        return Optional.of(new MassUploadTaskSheetParsedRow(
                trackingId,
                MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.ACTION),
                MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.REMARKS),
                ComTaskStatusCode.STARTED.getCode(),
                MassUploadApplyCellSupport.parseLocalDateStrictForTask(
                        MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.PLAN_START), "Plan 시작일"),
                MassUploadApplyCellSupport.parseLocalDateStrictForTask(
                        MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.PLAN_END), "Plan 종료일"),
                null,
                null));
    }

    /**
     * IL2 — Plan 열과 Act/FC 열을 각각 파싱. Act/FC가 비어 있으면 null (Plan 값으로 execution 슬롯을 채우지 않음).
     */
    static Optional<MassUploadTaskSheetParsedRow> parseIl2Row(TaskUploadRowDto row) {
        Integer trackingId = MassUploadApplyCellSupport.parseInteger(
                MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.TASK_TRACKING_ID));
        if (trackingId == null) {
            return Optional.empty();
        }
        return Optional.of(new MassUploadTaskSheetParsedRow(
                trackingId,
                MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.ACTION),
                MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.REMARKS),
                ComTaskStatusCode.STARTED.getCode(),
                MassUploadApplyCellSupport.parseLocalDateStrictForTask(
                        MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.PLAN_START), "Plan 시작일"),
                MassUploadApplyCellSupport.parseLocalDateStrictForTask(
                        MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.PLAN_END), "Plan 종료일"),
                MassUploadApplyCellSupport.parseLocalDateStrictForTask(
                        MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.START), "Act/FC 시작일"),
                MassUploadApplyCellSupport.parseLocalDateStrictForTask(
                        MassUploadApplyCellSupport.cellTask(row, MassUploadHeader.END), "Act/FC 종료일")));
    }
}
