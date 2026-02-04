package com.lge.winx.biz.lookup.persistence.repository;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureAccountJpaRepository extends JpaRepository<MeasureAccount, String>, JpaSpecificationExecutor<MeasureAccount> {

    List<MeasureAccount> findByIsActiveTrueOrderBySortOrderAsc();
}
