package com.lge.winx.biz.measure.measurelog.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;


/**
 * Potential History 저장 UseCase.
 */
public interface PotentialHistoryLogSaveUseCase {

    /**
     * Potential 변경 이력(History)과 로그를 저장한다.
     *
     * @param potential      DB에 저장되어 있는 MeasurePotential (기존 값)
     * @param originalDetail DB에 저장되어 있는 MeasurePotentialDetail (기존 값)
     * @param itemRequest    클라이언트에서 전달된 새로운 값
     * @param measure        NodeMeasure 값
     * @param requesterId    요청자 ID
     * @param now            요청 시각
     * @param isNew          신규 생성 여부 (true: 신규, false: 수정)
     * @param version        node_measure 단위로 미리 채번한 버전 (한 요청 내 동일 버전 공유)
     */
    void savePotentialHistoryAndLog(
            MeasurePotential potential,
            MeasurePotentialDetail originalDetail,
            SavePotentialExecutionItemRequest itemRequest,
            NodeMeasure measure,
            String requesterId,
            LocalDateTime now,
            boolean isNew,
            int version);

    /**
     * Potential 변경 이력(History)과 로그를 저장한다. (MeasurePotentialDetail 기반)
     *
     * @param potential        DB에 저장되어 있는 MeasurePotential (기존 값)
     * @param originalDetail   DB에 저장되어 있는 MeasurePotentialDetail (기존 값, 신규 시 null)
     * @param newDetail        변경/신규 MeasurePotentialDetail (새로운 값)
     * @param measure          NodeMeasure 값
     * @param requesterId      요청자 ID
     * @param now              요청 시각
     * @param isNew            신규 detail 여부 (true: 신규, false: 수정)
     * @param isPotentialNew   potential 행 자체가 신규인지 여부 — true이면 헤더 is_changed_* 플래그도 true로 기록
     * @param version          node_measure 단위로 미리 채번한 버전
     */
    void savePotentialHistoryAndLog(
            MeasurePotential potential,
            MeasurePotentialDetail originalDetail,
            MeasurePotentialDetail newDetail,
            NodeMeasure measure,
            String requesterId,
            LocalDateTime now,
            boolean isNew,
            boolean isPotentialNew,
            int version);

    /**
     * 동일 버전·동일 potential에 대해 헤더 1건({@code measure_potential_history})만 두고,
     * 연도별 스냅샷은 {@code measure_potential_detail_history}로만 여러 건 저장한다.
     */
    void savePotentialHistoryAndLogForPotential(
            MeasurePotential potentialBaseline,
            Map<Long, MeasurePotentialDetail> oldDetailsById,
            List<MeasurePotentialDetail> newDetails,
            boolean isPotentialNew,
            int version,
            NodeMeasure measure,
            String requesterId,
            LocalDateTime now);

}
