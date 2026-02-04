package com.lge.winx.common.persistence.repository;

import com.lge.winx.common.persistence.entity.ComCode;
import com.lge.winx.common.persistence.entity.ComCodeId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ComCodeJpaRepository extends JpaRepository<ComCode, ComCodeId> {

    List<ComCode> findByGroupCodeAndIsActiveTrueOrderBySortOrderAsc(String groupCode);

    List<ComCode> findByGroupCodeAndCodeInAndIsActiveTrue(String groupCode, List<String> codes);
}
