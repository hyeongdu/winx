package com.lge.winx.biz.measure.massupload.application.parse;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadParseResult;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 파싱 결과를 Measure 단위로 묶는 Map 생성.
 * <p>키: Measure ID(tracking_id) 우선, 없으면 Mapping code. 스펙 4: Measure ID > Mapping code.</p>
 * <p>값: Measure 1행 + 해당 Measure를 참조하는 Task/Potential 행 목록.</p>
 * <p><b>중복 키</b>: Map 키 문자열은 유일하다. Measure 시트에서 같은 키가 반복되면 {@code put}으로
 * 마지막 행만 {@code measureRow}로 남는다. Task/Potential은 동일 부모 키를 여러 행이 쓸 수 있으며
 * {@code computeIfAbsent} 후 리스트에 누적된다.</p>
 */
@Component
public class MassUploadMapBuilder {

    /**
     * 3개 시트 행을 Measure 키 기준으로 그룹핑.
     *
     * @param parseResult 파서 결과 (measure/task/potential 행 목록)
     * @return 키=Measure ID 또는 Mapping code, 값=해당 Measure + Task/Potential 행 목록
     */
    public Map<String, MeasureTaskPotentialDto> buildMap(MassUploadParseResult parseResult) {
        // 삽입 순서 유지 → 이후 검증/응답과 행 순서 일관
        Map<String, MeasureTaskPotentialDto> map = new LinkedHashMap<>();
        // 키당 엔트리 1개. Measure는 put(같은 키면 measureRow 덮어씀), Task·Potential은 리스트에만 추가

        // Measure 시트: 키별 본문(measureRow) + 빈 Task/Potential 리스트
        for (MeasureUploadRowDto row : parseResult.getMeasureRows()) {
            String key = resolveMeasureKey(row);
            // 키 없음 → Map 미포함(검증 단계에서 처리)
            if (key == null || key.isBlank()) {
                continue;
            }
            map.put(key, MeasureTaskPotentialDto.builder()
                    .measureRow(row)
                    .taskRows(new java.util.ArrayList<>())
                    .potentialRows(new java.util.ArrayList<>())
                    .build());
        }

        // Task 시트: 부모 키 = Measure ID, 없으면 Mapping code
        for (TaskUploadRowDto row : Optional.ofNullable(parseResult.getTaskRows()).orElse(java.util.Collections.emptyList())) {
            String key = getCell(row, MassUploadHeader.MEASURE_ID).or(() -> getCell(row, MassUploadHeader.MAPPING_CODE)).orElse(null);
            if (key == null || key.isBlank()) {
                continue;
            }
            // Measure 시트에 없는 키여도 엔트리 생성 → 고아 Task·신규 조합 등 검증 가능
            map.computeIfAbsent(key, k -> MeasureTaskPotentialDto.builder()
                    .measureRow(null)
                    .taskRows(new java.util.ArrayList<>())
                    .potentialRows(new java.util.ArrayList<>())
                    .build()).getTaskRows().add(row);
        }

        // Potential 시트: Task와 동일한 부모 키 규칙
        for (PotentialUploadRowDto row : Optional.ofNullable(parseResult.getPotentialRows()).orElse(java.util.Collections.emptyList())) {
            String key = getCell(row, MassUploadHeader.MEASURE_ID).or(() -> getCell(row, MassUploadHeader.MAPPING_CODE)).orElse(null);
            if (key == null || key.isBlank()) {
                continue;
            }
            map.computeIfAbsent(key, k -> MeasureTaskPotentialDto.builder()
                    .measureRow(null)
                    .taskRows(new java.util.ArrayList<>())
                    .potentialRows(new java.util.ArrayList<>())
                    .build()).getPotentialRows().add(row);
        }

        return map;
    }

    /** Measure 행에서 그룹 키 추출: Measure ID 우선, 없으면 Mapping code. */
    private String resolveMeasureKey(MeasureUploadRowDto row) {
        String id = getCell(row, MassUploadHeader.MEASURE_ID).orElse(null);
        if (id != null && !id.isBlank()) {
            return id.trim();
        }
        return getCell(row, MassUploadHeader.MAPPING_CODE).orElse(null);
    }

    /** 헤더명 기준 셀 값. null/공백이면 empty (시트 타입별 오버로드). */
    private Optional<String> getCell(MeasureUploadRowDto row, String col) {
        if (row.getCells() == null) {
            return Optional.empty();
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return Optional.ofNullable(v).map(String::trim).filter(s -> !s.isBlank());
    }

    private Optional<String> getCell(TaskUploadRowDto row, String col) {
        if (row.getCells() == null) {
            return Optional.empty();
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return Optional.ofNullable(v).map(String::trim).filter(s -> !s.isBlank());
    }

    /** @see #getCell(MeasureUploadRowDto, String) */
    private Optional<String> getCell(PotentialUploadRowDto row, String col) {
        if (row.getCells() == null) {
            return Optional.empty();
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return Optional.ofNullable(v).map(String::trim).filter(s -> !s.isBlank());
    }
}
