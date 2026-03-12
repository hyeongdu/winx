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
    public Optional<ModuleTarget> findByIdAndBusinessId(Long targetId, Long businessId) {
        return moduleTargetJpaRepository.findByIdAndNodeBusinessIdAndIsActiveTrue(targetId, businessId);
    }

    @Override
    public void save(ModuleTarget moduleTarget) {
        moduleTargetJpaRepository.save(moduleTarget);
    }
}
