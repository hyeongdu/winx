package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import java.util.Optional;

public interface BusinessUpdatePort {
    Optional<NodeBusiness> findActiveBusinessById(Long businessId);

    boolean existsActiveBusinessByNameAndIdNot(String businessName, Long businessId);
}
