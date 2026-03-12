package com.lge.winx.biz.lookup.persistence.repository;

import com.lge.winx.biz.lookup.persistence.entity.MeasureTypeBusiness;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureTypeBusinessJpaRepository extends JpaRepository<MeasureTypeBusiness, Long> {

    List<MeasureTypeBusiness> findByNodeBusinessId(Long nodeBusinessId);

    Optional<MeasureTypeBusiness> findByMeasureTypeCodeAndNodeBusinessId(String measureTypeCode, Long nodeBusinessId);
}
