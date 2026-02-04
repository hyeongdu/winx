package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import java.util.List;

public interface BusinessCardQueryPort {
    List<NodeBusiness> findActiveBusinessesOrderByName();

    List<NodeBusiness> findActiveBusinessesByIdsOrderByName(List<Long> ids);

    List<NodeBusiness> findActiveVisibleBusinessesOrderByName();

    List<NodeBusiness> findActiveVisibleBusinessesByIdsOrderByName(List<Long> ids);
}
