package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasureUpdateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NodeMeasureUpdateTimeJpaRepository extends JpaRepository<NodeMeasureUpdateTime, Long> {

    Optional<NodeMeasureUpdateTime> findByNodeMeasureId(Long nodeMeasureId);
}
