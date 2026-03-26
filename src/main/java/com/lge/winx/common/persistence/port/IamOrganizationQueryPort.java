package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.IamOrganization;
import java.util.Optional;

public interface IamOrganizationQueryPort {

    Optional<IamOrganization> findLatestByOrganizationId(String organizationId);
}
