package com.lge.winx.biz.measure.measureLog.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.time.LocalDateTime;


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
     * @param potential      DB에 저장되어 있는 MeasurePotential (기존 값)
     * @param originalDetail DB에 저장되어 있는 MeasurePotentialDetail (기존 값, 신규 시 null)
     * @param newDetail      변경/신규 MeasurePotentialDetail (새로운 값)
     * @param measure        NodeMeasure 값
     * @param requesterId    요청자 ID
     * @param now            요청 시각
     * @param isNew          신규 생성 여부 (true: 신규, false: 수정)
     * @param version        node_measure 단위로 미리 채번한 버전
     */
    void savePotentialHistoryAndLog(
            MeasurePotential potential,
            MeasurePotentialDetail originalDetail,
            MeasurePotentialDetail newDetail,
            NodeMeasure measure,
            String requesterId,
            LocalDateTime now,
            boolean isNew,
            int version);

    /**
     * Potential 삭제 이력(History)과 로그를 저장한다.
     * parent History 1건 + 각 Detail마다 DetailHistory 1건씩 기록한다.
     *
     * @param potential   삭제 대상 MeasurePotential
     * @param lastDetails 삭제 시점의 MeasurePotentialDetail 목록 (없으면 빈 리스트)
     * @param measure     NodeMeasure
     * @param requesterId 요청자 ID
     * @param now         요청 시각
     * @param version     node_measure 단위로 미리 채번한 버전
     */
    void savePotentialDeletionHistoryAndLog(
            MeasurePotential potential,
            java.util.List<MeasurePotentialDetail> lastDetails,
            NodeMeasure measure,
            String requesterId,
            LocalDateTime now,
            int version);
}
