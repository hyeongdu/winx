package com.lge.winx.common.persistence.repository;

import com.lge.winx.common.persistence.entity.ComCode;
import com.lge.winx.common.persistence.entity.ComCodeId;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ComCodeJpaRepository extends JpaRepository<ComCode, ComCodeId> {

    List<ComCode> findByGroupCodeAndIsActiveTrueOrderBySortOrderAsc(String groupCode);

    List<ComCode> findByGroupCodeAndCodeInAndIsActiveTrue(String groupCode, List<String> codes);

    /** group_code + name_en으로 code 조회 (Mass Upload 영문 → code). */
    Optional<ComCode> findFirstByGroupCodeAndNameEnIgnoreCase(String groupCode, String nameEn);
}
