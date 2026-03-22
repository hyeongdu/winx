package com.lge.winx.biz.measure.massupload.application;

import com.lge.winx.biz.measure.massupload.api.dto.MassUploadAppliedItemDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadGroupFailureDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadGroupItemDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadGroupSectionDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadGroupSummaryDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadGroupViewDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadCellUtil;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadExcelParser;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 행 단위 applied/notApplied로부터 그룹 단위 응답(group-v1)을 조립한다.
 */
@Component
public class MassUploadGroupResponseAssembler {

    private static final String KIND_CREATE = "CREATE";
    private static final String KIND_MODIFY = "MODIFY";
    private static final String MSG_SUCCESS = "업로드 완료";
    private static final String MSG_FAILED = "일부 행 검증 실패";
    /** Map 키로 묶이지 않은 notApplied 행 전용 그룹 */
    private static final String MSG_FAILED_UNMATCHED = "일부 행 검증 실패 (Measure 그룹과 매칭되지 않음)";

    /**
     * Map 키(그룹) 순서를 유지한 채 그룹 뷰를 만든다.
     *
     * @param map           Measure 키 → Task/Potential 묶음
     * @param appliedItems  적용 후 tracking_id가 보강된 목록 권장
     * @param notAppliedItems 검증 실패 행 목록
     * @param groupKeyToNodeMeasureId Apply 단계에서 확정한 Map 키 → node_measure.id (없으면 null)
     */
    public MassUploadGroupViewDto assemble(Map<String, MeasureTaskPotentialDto> map,
                                           List<MassUploadAppliedItemDto> appliedItems,
                                           List<MassUploadNotAppliedItemDto> notAppliedItems,
                                           Map<String, Long> groupKeyToNodeMeasureId) {
        if (map == null || map.isEmpty()) {
            return emptyView();
        }
        Map<String, Long> pkByKey = groupKeyToNodeMeasureId != null ? groupKeyToNodeMeasureId : Map.of();
        List<MassUploadAppliedItemDto> applied = appliedItems != null ? appliedItems : List.of();
        List<MassUploadNotAppliedItemDto> notApplied = notAppliedItems != null ? notAppliedItems : List.of();

        Map<String, List<MassUploadNotAppliedItemDto>> failuresByKey = new LinkedHashMap<>();
        for (String k : map.keySet()) {
            failuresByKey.put(k, new ArrayList<>());
        }
        for (MassUploadNotAppliedItemDto item : notApplied) {
            String key = resolveGroupKey(item, map);
            if (key != null && failuresByKey.containsKey(key)) {
                failuresByKey.get(key).add(item);
            }
        }
        List<MassUploadNotAppliedItemDto> unmatchedFailures = new ArrayList<>();
        for (MassUploadNotAppliedItemDto item : notApplied) {
            String key = resolveGroupKey(item, map);
            if (key == null || !failuresByKey.containsKey(key)) {
                unmatchedFailures.add(item);
            }
        }

        List<MassUploadGroupItemDto> appliedGroups = new ArrayList<>();
        List<MassUploadGroupItemDto> failedGroups = new ArrayList<>();
        int createAttempted = 0;
        int modifyAttempted = 0;
        int createSucceeded = 0;
        int modifySucceeded = 0;

        for (Map.Entry<String, MeasureTaskPotentialDto> e : map.entrySet()) {
            String groupKey = e.getKey();
            MeasureTaskPotentialDto dto = e.getValue();
            boolean isModify = isModifyGroup(dto);
            if (isModify) {
                modifyAttempted++;
            } else {
                createAttempted++;
            }
            List<MassUploadNotAppliedItemDto> failures = failuresByKey.getOrDefault(groupKey, List.of());
            if (!failures.isEmpty()) {
                failedGroups.add(buildFailedGroup(groupKey, dto, failures, pkByKey));
                continue;
            }
            if (!hasAnyAppliedInGroup(groupKey, dto, applied)) {
                failedGroups.add(buildFailedGroup(groupKey, dto, List.of(
                        syntheticFailure("그룹 내 적용된 행이 없습니다.")), pkByKey));
                continue;
            }
            appliedGroups.add(buildSuccessGroup(groupKey, dto, applied, pkByKey));
            if (isModify) {
                modifySucceeded++;
            } else {
                createSucceeded++;
            }
        }

        if (!unmatchedFailures.isEmpty()) {
            failedGroups.add(MassUploadGroupItemDto.builder()
                    .trackingId(null)
                    .nodeMeasureId(null)
                    .mappingCode(null)
                    .measureName(null)
                    .kind(KIND_CREATE)
                    .message(MSG_FAILED_UNMATCHED)
                    .failures(unmatchedFailures.stream()
                            .map(MassUploadGroupResponseAssembler::toFailureDto)
                            .collect(Collectors.toList()))
                    .build());
        }

        int succeeded = appliedGroups.size();
        int failed = failedGroups.size();
        MassUploadGroupSummaryDto summary = MassUploadGroupSummaryDto.builder()
                .totalGroups(map.size())
                .createAttempted(createAttempted)
                .modifyAttempted(modifyAttempted)
                .createSucceeded(createSucceeded)
                .modifySucceeded(modifySucceeded)
                .succeededGroups(succeeded)
                .failedGroups(failed)
                .build();

        return MassUploadGroupViewDto.builder()
                .schemaVersion(MassUploadGroupViewDto.SCHEMA_GROUP_V1)
                .summary(summary)
                .applied(MassUploadGroupSectionDto.builder()
                        .count(appliedGroups.size())
                        .groups(appliedGroups)
                        .build())
                .notApplied(MassUploadGroupSectionDto.builder()
                        .count(failedGroups.size())
                        .groups(failedGroups)
                        .build())
                .build();
    }

    /** {@link #assemble(Map, List, List, Map)} 에서 PK 맵 없이 호출할 때 사용 */
    public MassUploadGroupViewDto assemble(Map<String, MeasureTaskPotentialDto> map,
                                           List<MassUploadAppliedItemDto> appliedItems,
                                           List<MassUploadNotAppliedItemDto> notAppliedItems) {
        return assemble(map, appliedItems, notAppliedItems, null);
    }

    private static MassUploadGroupViewDto emptyView() {
        return MassUploadGroupViewDto.builder()
                .schemaVersion(MassUploadGroupViewDto.SCHEMA_GROUP_V1)
                .summary(MassUploadGroupSummaryDto.builder()
                        .totalGroups(0)
                        .createAttempted(0)
                        .modifyAttempted(0)
                        .createSucceeded(0)
                        .modifySucceeded(0)
                        .succeededGroups(0)
                        .failedGroups(0)
                        .build())
                .applied(MassUploadGroupSectionDto.builder().count(0).groups(Collections.emptyList()).build())
                .notApplied(MassUploadGroupSectionDto.builder().count(0).groups(Collections.emptyList()).build())
                .build();
    }

    private static MassUploadNotAppliedItemDto syntheticFailure(String message) {
        return MassUploadNotAppliedItemDto.builder()
                .sheet("")
                .row(null)
                .field(null)
                .errorCode("GROUP_EMPTY")
                .message(message)
                .value(null)
                .actionHint(null)
                .trackingId(null)
                .mappingCode(null)
                .build();
    }

    /**
     * Measure 행이 있으면 Measure ID 유무로, 고아 그룹이면 Task/Potential 행의 Measure ID 입력 여부로 판별.
     */
    private static boolean isModifyGroup(MeasureTaskPotentialDto dto) {
        if (dto == null) {
            return false;
        }
        if (dto.getMeasureRow() != null) {
            String mid = cell(dto.getMeasureRow(), MassUploadHeader.MEASURE_ID);
            return mid != null && !mid.isBlank();
        }
        for (TaskUploadRowDto t : dto.getTaskRows()) {
            String mid = cellTask(t, MassUploadHeader.MEASURE_ID);
            if (mid != null && !mid.isBlank()) {
                return true;
            }
        }
        for (PotentialUploadRowDto p : dto.getPotentialRows()) {
            String mid = cellPotential(p, MassUploadHeader.MEASURE_ID);
            if (mid != null && !mid.isBlank()) {
                return true;
            }
        }
        return false;
    }

    private static MassUploadGroupItemDto buildSuccessGroup(String groupKey, MeasureTaskPotentialDto dto,
                                                            List<MassUploadAppliedItemDto> applied,
                                                            Map<String, Long> groupKeyToNodeMeasureId) {
        String kind = isModifyGroup(dto) ? KIND_MODIFY : KIND_CREATE;
        String tid = resolveDisplayTrackingId(groupKey, dto, applied);
        String mapping = resolveMappingCode(dto);
        String name = resolveMeasureName(dto);
        Long nodeMeasureId = groupKeyToNodeMeasureId != null ? groupKeyToNodeMeasureId.get(groupKey) : null;
        return MassUploadGroupItemDto.builder()
                .trackingId(tid)
                .nodeMeasureId(nodeMeasureId)
                .mappingCode(mapping)
                .measureName(name)
                .kind(kind)
                .message(MSG_SUCCESS)
                .failures(null)
                .build();
    }

    private static MassUploadGroupItemDto buildFailedGroup(String groupKey, MeasureTaskPotentialDto dto,
                                                           List<MassUploadNotAppliedItemDto> failures,
                                                           Map<String, Long> groupKeyToNodeMeasureId) {
        String kind = isModifyGroup(dto) ? KIND_MODIFY : KIND_CREATE;
        String tid = dto != null && dto.getMeasureRow() != null
                ? trimOrNull(cell(dto.getMeasureRow(), MassUploadHeader.MEASURE_ID))
                : null;
        if (tid == null) {
            tid = trimOrNull(groupKey);
            if (tid != null && dto != null && dto.getMeasureRow() != null) {
                String mc = trimOrNull(cell(dto.getMeasureRow(), MassUploadHeader.MAPPING_CODE));
                if (tid.equals(mc)) {
                    tid = null;
                }
            }
        }
        String mapping = resolveMappingCode(dto);
        if (mapping == null && dto != null && dto.getMeasureRow() == null) {
            mapping = trimOrNull(groupKey);
        }
        String name = resolveMeasureName(dto);
        List<MassUploadGroupFailureDto> failureDtos = failures.stream()
                .map(MassUploadGroupResponseAssembler::toFailureDto)
                .collect(Collectors.toList());
        Long nodeMeasureId = groupKeyToNodeMeasureId != null ? groupKeyToNodeMeasureId.get(groupKey) : null;
        return MassUploadGroupItemDto.builder()
                .trackingId(tid)
                .nodeMeasureId(nodeMeasureId)
                .mappingCode(mapping)
                .measureName(name)
                .kind(kind)
                .message(MSG_FAILED)
                .failures(failureDtos)
                .build();
    }

    private static MassUploadGroupFailureDto toFailureDto(MassUploadNotAppliedItemDto item) {
        return MassUploadGroupFailureDto.builder()
                .sheet(item.getSheet())
                .row(item.getRow())
                .errorCode(item.getErrorCode())
                .message(item.getMessage())
                .field(item.getField())
                .build();
    }

    private static String resolveDisplayTrackingId(String groupKey, MeasureTaskPotentialDto dto,
                                                   List<MassUploadAppliedItemDto> applied) {
        for (MassUploadAppliedItemDto a : applied) {
            if (!appliedBelongsToGroup(a, groupKey, dto)) {
                continue;
            }
            if (MassUploadExcelParser.SHEET_MEASURE_UPLOAD.equals(a.getSheet())) {
                String t = trimOrNull(a.getTrackingId());
                if (t != null) {
                    return t;
                }
            }
        }
        for (MassUploadAppliedItemDto a : applied) {
            if (!appliedBelongsToGroup(a, groupKey, dto)) {
                continue;
            }
            String t = trimOrNull(a.getTrackingId());
            if (t != null) {
                return t;
            }
        }
        if (dto != null && dto.getMeasureRow() != null) {
            String mid = trimOrNull(cell(dto.getMeasureRow(), MassUploadHeader.MEASURE_ID));
            if (mid != null) {
                return mid;
            }
        }
        return trimOrNull(groupKey);
    }

    private static String resolveMappingCode(MeasureTaskPotentialDto dto) {
        if (dto == null || dto.getMeasureRow() == null) {
            return null;
        }
        return trimOrNull(cell(dto.getMeasureRow(), MassUploadHeader.MAPPING_CODE));
    }

    private static String resolveMeasureName(MeasureTaskPotentialDto dto) {
        if (dto == null || dto.getMeasureRow() == null) {
            return null;
        }
        return trimOrNull(cell(dto.getMeasureRow(), MassUploadHeader.MEASURE_NAME));
    }

    private static boolean hasAnyAppliedInGroup(String groupKey, MeasureTaskPotentialDto dto,
                                                List<MassUploadAppliedItemDto> applied) {
        for (MassUploadAppliedItemDto a : applied) {
            if (appliedBelongsToGroup(a, groupKey, dto)) {
                return true;
            }
        }
        return false;
    }

    private static boolean appliedBelongsToGroup(MassUploadAppliedItemDto a, String groupKey, MeasureTaskPotentialDto dto) {
        String tid = trimOrNull(a.getTrackingId());
        if (tid != null && groupKey.equals(tid)) {
            return true;
        }
        String mc = trimOrNull(a.getMappingCode());
        if (mc != null && groupKey.equals(mc)) {
            return true;
        }
        if (a.getRow() == null || a.getSheet() == null || dto == null) {
            return false;
        }
        if (MassUploadExcelParser.SHEET_MEASURE_UPLOAD.equals(a.getSheet()) && dto.getMeasureRow() != null
                && Objects.equals(a.getRow(), dto.getMeasureRow().getRowNumber())) {
            return true;
        }
        for (TaskUploadRowDto t : dto.getTaskRows()) {
            if (MassUploadExcelParser.SHEET_TASK_UPLOAD.equals(a.getSheet())
                    && Objects.equals(a.getRow(), t.getRowNumber())) {
                return true;
            }
        }
        for (PotentialUploadRowDto p : dto.getPotentialRows()) {
            if (MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD.equals(a.getSheet())
                    && Objects.equals(a.getRow(), p.getRowNumber())) {
                return true;
            }
        }
        return false;
    }

    /**
     * notApplied 행을 Map 그룹 키에 매핑. trackingId / mappingCode 우선, 없으면 시트+행으로 소속 그룹 탐색.
     */
    static String resolveGroupKey(MassUploadNotAppliedItemDto item, Map<String, MeasureTaskPotentialDto> map) {
        String tid = trimOrNull(item.getTrackingId());
        if (tid != null && map.containsKey(tid)) {
            return tid;
        }
        String mc = trimOrNull(item.getMappingCode());
        if (mc != null && map.containsKey(mc)) {
            return mc;
        }
        String sheet = item.getSheet();
        Integer row = item.getRow();
        if (sheet == null || row == null) {
            return null;
        }
        for (Map.Entry<String, MeasureTaskPotentialDto> e : map.entrySet()) {
            MeasureTaskPotentialDto dto = e.getValue();
            if (MassUploadExcelParser.SHEET_MEASURE_UPLOAD.equals(sheet) && dto.getMeasureRow() != null
                    && row.equals(dto.getMeasureRow().getRowNumber())) {
                return e.getKey();
            }
            for (TaskUploadRowDto t : dto.getTaskRows()) {
                if (MassUploadExcelParser.SHEET_TASK_UPLOAD.equals(sheet) && row.equals(t.getRowNumber())) {
                    return e.getKey();
                }
            }
            for (PotentialUploadRowDto p : dto.getPotentialRows()) {
                if (MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD.equals(sheet) && row.equals(p.getRowNumber())) {
                    return e.getKey();
                }
            }
        }
        return null;
    }

    private static String cell(MeasureUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        return MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
    }

    private static String cellTask(TaskUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        return MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
    }

    private static String cellPotential(PotentialUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        return MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
    }

    private static String trimOrNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
