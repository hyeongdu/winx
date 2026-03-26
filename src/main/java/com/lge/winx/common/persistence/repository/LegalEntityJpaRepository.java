package com.lge.winx.common.persistence.repository;

import com.lge.winx.common.persistence.entity.LegalEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LegalEntityJpaRepository extends JpaRepository<LegalEntity, String> {

    List<LegalEntity> findByIsActiveTrueOrderBySortOrderAsc();

    List<LegalEntity> findByCodeIn(List<String> codes);

    Optional<LegalEntity> findFirstByName(String name);

    Optional<LegalEntity> findFirstByNameEnIgnoreCase(String nameEn);

    Optional<LegalEntity> findTopByCodeStartingWithOrderByCodeDesc(String prefix);
}
