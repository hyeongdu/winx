package com.lge.winx.biz.moduletarget.persistence.repository;

import com.lge.winx.biz.moduletarget.persistence.entity.ModuleTarget;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModuleTargetJpaRepository extends JpaRepository<ModuleTarget, Long> {

    Optional<ModuleTarget> findByIdAndIsActiveTrue(Long id);

    Optional<ModuleTarget> findByNodeModuleIdAndYearAndIsActiveTrue(Long nodeModuleId, Integer year);
}
