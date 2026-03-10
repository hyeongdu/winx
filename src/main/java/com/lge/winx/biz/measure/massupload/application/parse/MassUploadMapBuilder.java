package com.lge.winx.biz.measure.massupload.application.parse;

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
 */
@Component
public class MassUploadMapBuilder {

    /** 엑셀 컬럼명: Measure ID (tracking_id) */
    private static final String COL_MEASURE_ID = "Measure ID";
    /** 엑셀 컬럼명: Mapping Code (신규 행 식별용) */
    private static final String COL_MAPPING_CODE = "Mapping Code";

    /**
     * 3개 시트 행을 Measure 키 기준으로 그룹핑.
     *
     * @param parseResult 파서 결과 (measure/task/potential 행 목록)
     * @return 키=Measure ID 또는 Mapping code, 값=해당 Measure + Task/Potential 행 목록
     */
    public Map<String, MeasureTaskPotentialDto> buildMap(MassUploadParseResult parseResult) {
        Map<String, MeasureTaskPotentialDto> map = new LinkedHashMap<>();

        for (MeasureUploadRowDto row : parseResult.getMeasureRows()) {
            String key = resolveMeasureKey(row);
            if (key == null || key.isBlank()) {
                continue;
            }
            map.put(key, MeasureTaskPotentialDto.builder()
                    .measureRow(row)
                    .taskRows(new java.util.ArrayList<>())
                    .potentialRows(new java.util.ArrayList<>())
                    .build());
        }

        for (TaskUploadRowDto row : Optional.ofNullable(parseResult.getTaskRows()).orElse(java.util.Collections.emptyList())) {
            String key = getCell(row, COL_MEASURE_ID).or(() -> getCell(row, COL_MAPPING_CODE)).orElse(null);
            if (key == null || key.isBlank()) {
                continue;
            }
            map.computeIfAbsent(key, k -> MeasureTaskPotentialDto.builder()
                    .measureRow(null)
                    .taskRows(new java.util.ArrayList<>())
                    .potentialRows(new java.util.ArrayList<>())
                    .build()).getTaskRows().add(row);
        }

        for (PotentialUploadRowDto row : Optional.ofNullable(parseResult.getPotentialRows()).orElse(java.util.Collections.emptyList())) {
            String key = getCell(row, COL_MEASURE_ID).or(() -> getCell(row, COL_MAPPING_CODE)).orElse(null);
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

    /** Measure 행에서 키 추출: Measure ID 있으면 사용, 없으면 Mapping code (스펙 우선순위) */
    private String resolveMeasureKey(MeasureUploadRowDto row) {
        String id = getCell(row, COL_MEASURE_ID).orElse(null);
        if (id != null && !id.isBlank()) {
            return id.trim();
        }
        return getCell(row, COL_MAPPING_CODE).orElse(null);
    }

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

    private Optional<String> getCell(PotentialUploadRowDto row, String col) {
        if (row.getCells() == null) {
            return Optional.empty();
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return Optional.ofNullable(v).map(String::trim).filter(s -> !s.isBlank());
    }
}
