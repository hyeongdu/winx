package com.lge.winx.biz.lookup.persistence.repository;

import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequencyBusiness;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureFrequencyBusinessJpaRepository extends JpaRepository<MeasureFrequencyBusiness, Long> {

    List<MeasureFrequencyBusiness> findByNodeBusinessId(Long nodeBusinessId);

    Optional<MeasureFrequencyBusiness> findByMeasureFrequencyCodeAndNodeBusinessId(String measureFrequencyCode, Long nodeBusinessId);
}
