package com.lge.winx.biz.measure.approval.application.enums;

import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 레벨별 승인 프로세스 (IL1~IL4).
 * 목표 레벨(toMeasureLevelCode) 기준: measure_level.code 01=PLAN, 02=IMPLEMENTATION, 03=REALIZATION, 04=REALIZATION_APPROVED.
 * IL1: PMO 단일 / IL2: Controller → Module Leader → PMO 순차 / IL3, IL4: Controller 단일.
 */
@Getter
@RequiredArgsConstructor
public enum LevelApprovalProcess {

    IL1("01", "PLAN", Collections.singletonList(MeasureApproverRole.PMO)),
    IL2("02", "IMPLEMENTATION", Arrays.asList(MeasureApproverRole.CONTROLLER, MeasureApproverRole.MODULE_LEADER, MeasureApproverRole.PMO)),
    IL3("03", "REALIZATION", Collections.singletonList(MeasureApproverRole.CONTROLLER)),
    IL4("04", "REALIZATION_APPROVED", Collections.singletonList(MeasureApproverRole.CONTROLLER)),
    ;

    private final String levelCode;
    private final String levelName;
    private final List<MeasureApproverRole> sequence;

    /**
     * 목표 레벨(toMeasureLevelCode) measure_level.code(01~04)로 프로세스 조회
     */
    public static LevelApprovalProcess fromLevelCode(String levelCode) {
        if (levelCode == null) return null;
        for (LevelApprovalProcess p : values()) {
            if (p.levelCode.equals(levelCode)) return p;
        }
        return null;
    }

    /**
     * 현재 차례(currentOrder, 1-based) 승인 후 다음 승인자 ID. 없으면 empty(최종 승인).
     */
    public Optional<Long> getNextApproverId(NodeMeasureDto measure, int currentOrder) {
        int nextOrder = currentOrder + 1;
        if (nextOrder > sequence.size()) return Optional.empty();
        Long id = sequence.get(nextOrder - 1).getApproverId(measure);
        return Optional.ofNullable(id);
    }

    /** 순차 승인 여부 (승인자 2명 이상) */
    public boolean isSequential() {
        return sequence.size() > 1;
    }
}
