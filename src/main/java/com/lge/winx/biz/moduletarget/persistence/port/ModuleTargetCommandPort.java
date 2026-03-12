package com.lge.winx.biz.moduletarget.persistence.port;

import com.lge.winx.biz.moduletarget.persistence.entity.ModuleTarget;
import java.util.Optional;

public interface ModuleTargetCommandPort {

    Optional<ModuleTarget> findByIdAndBusinessId(Long targetId, Long businessId);

    void save(ModuleTarget moduleTarget);
}
