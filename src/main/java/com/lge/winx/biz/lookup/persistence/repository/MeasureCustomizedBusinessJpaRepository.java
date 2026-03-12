package com.lge.winx.biz.lookup.persistence.repository;

import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomizedBusiness;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureCustomizedBusinessJpaRepository extends JpaRepository<MeasureCustomizedBusiness, Long> {

    List<MeasureCustomizedBusiness> findByNodeBusinessId(Long nodeBusinessId);

    Optional<MeasureCustomizedBusiness> findByMeasureCustomizedCodeAndNodeBusinessId(String measureCustomizedCode, Long nodeBusinessId);
}
