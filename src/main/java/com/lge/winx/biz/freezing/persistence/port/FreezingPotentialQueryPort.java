package com.lge.winx.biz.freezing.persistence.port;

import com.lge.winx.biz.freezing.persistence.entity.FreezingPotential;
import java.util.Optional;

public interface FreezingPotentialQueryPort {
    Optional<FreezingPotential> findActiveByBusinessId(Long businessId);
}
