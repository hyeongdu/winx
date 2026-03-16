package com.lge.winx.biz.moduletarget.persistence.port;

import com.lge.winx.biz.moduletarget.persistence.entity.ModuleTarget;
import java.util.Optional;

public interface ModuleTargetCommandPort {

    Optional<ModuleTarget> findById(Long targetId);

    Optional<ModuleTarget> findByModuleIdAndYear(Long moduleId, Integer year);

    ModuleTarget save(ModuleTarget moduleTarget);
}
