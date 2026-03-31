package com.lge.winx.biz.measure.approval.application.enums;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 레벨별 승인 프로세스 (IL1~IL4).
 * 목표 레벨(toMeasureLevelCode) 기준: 01=IL1, 02=IL2, 03=IL3, 04=IL4 (MeasureLevelCode.code).
 * IL0→IL1 승인요청=IL1 / IL1→IL2=IL2 / IL2→IL3=IL3 / IL3→IL4=IL4.
 * IL1: PMO 단일 / IL2: Controller → Module Leader → PMO 순차 / IL3: Controller → Module Leader 순차 / IL4: Controller 단일.
 */
@Getter
@RequiredArgsConstructor
public enum LevelApprovalProcess {

    IL1("01", "IL1", "Identification", Collections.singletonList(MeasureApproverRole.PMO)),
    IL2("02", "IL2", "Detailing", Arrays.asList(MeasureApproverRole.CONTROLLER, MeasureApproverRole.MODULE_LEADER, MeasureApproverRole.PMO)),
    IL3("03", "IL3", "Implementation", Arrays.asList(MeasureApproverRole.CONTROLLER, MeasureApproverRole.MODULE_LEADER)),
    IL4("04", "IL4", "Realization", Collections.singletonList(MeasureApproverRole.CONTROLLER)),
    ;

    private final String levelCode;
    private final String levelName;
    /** 메일 본문 등에 사용하는 단계명 (예: Identification, Detailing) */
    private final String stageName;
    private final List<MeasureApproverRole> sequence;

    /** 메일용 단계 설명 (예: "IL1 Identification 단계") */
    public String getStageDescription() {
        return levelName + " " + stageName + " 단계";
    }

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
    public Optional<Long> getNextApproverId(NodeMeasure measure, int currentOrder) {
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
