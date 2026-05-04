package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSecurityUser;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasureSecurityUserRepository extends JpaRepository<MeasureSecurityUser, Long> {

    List<MeasureSecurityUser> findByNodeMeasureIdOrderByIdAsc(Long nodeMeasureId);

    boolean existsByNodeMeasureIdAndReaderId(Long nodeMeasureId, Long readerId);

    void deleteByNodeMeasureId(Long nodeMeasureId);
}
