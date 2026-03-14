package com.lge.winx.biz.moduletarget.persistence.adapter;

import com.lge.winx.biz.moduletarget.persistence.entity.ModuleTarget;
import com.lge.winx.biz.moduletarget.persistence.port.ModuleTargetCommandPort;
import com.lge.winx.biz.moduletarget.persistence.repository.ModuleTargetJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ModuleTargetCommandAdapter implements ModuleTargetCommandPort {

    private final ModuleTargetJpaRepository moduleTargetJpaRepository;

    @Override
    public Optional<ModuleTarget> findById(Long targetId) {
        return moduleTargetJpaRepository.findByIdAndIsActiveTrue(targetId);
    }

    @Override
    public Optional<ModuleTarget> findByModuleIdAndYear(Long moduleId, Integer year) {
        return moduleTargetJpaRepository.findByNodeModuleIdAndYearAndIsActiveTrue(moduleId, year);
    }

    @Override
    public ModuleTarget save(ModuleTarget moduleTarget) {
        return moduleTargetJpaRepository.save(moduleTarget);
    }
}
