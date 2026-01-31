package com.lge.winx.biz.measure.measureLog.persistence.adapter;

import com.lge.winx.biz.measure.measureLog.persistence.port.NodeMeasureUpdateTimePort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasureUpdateTime;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureUpdateTimeJpaRepository;
import java.time.LocalDateTime;
import java.util.Optional;

import com.lge.winx.shared.AppClock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeMeasureUpdateTimeAdapter implements NodeMeasureUpdateTimePort {

    private final NodeMeasureUpdateTimeJpaRepository nodeMeasureUpdateTimeJpaRepository;

    @Override
    public Optional<NodeMeasureUpdateTime> findByNodeMeasureId(Long nodeMeasureId) {
        return nodeMeasureUpdateTimeJpaRepository.findByNodeMeasureId(nodeMeasureId);
    }

    @Override
    public void updateTime(Long nodeMeasureId) {
        NodeMeasureUpdateTime entity = nodeMeasureUpdateTimeJpaRepository
                .findByNodeMeasureId(nodeMeasureId)
                .orElseGet(() -> {
                    NodeMeasureUpdateTime newEntity = new NodeMeasureUpdateTime();
                    newEntity.setNodeMeasureId(nodeMeasureId);
                    // 새로 들어가는 것 - 이전 데이터를 not null로 만들기 위해
                    newEntity.setCurrentUpdDtm(AppClock.nowDateTime());
                    return newEntity;
                });
        entity.setPrevUpdDtm(entity.getCurrentUpdDtm());
        entity.setCurrentUpdDtm(AppClock.nowDateTime());
        nodeMeasureUpdateTimeJpaRepository.save(entity);
    }
}
