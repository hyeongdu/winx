package com.lge.winx.biz.lookup.persistence.repository;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccountBusiness;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureAccountBusinessJpaRepository extends JpaRepository<MeasureAccountBusiness, Long> {

    List<MeasureAccountBusiness> findByNodeBusinessId(Long nodeBusinessId);

    Optional<MeasureAccountBusiness> findByMeasureAccountCodeAndNodeBusinessId(String measureAccountCode, Long nodeBusinessId);
}
