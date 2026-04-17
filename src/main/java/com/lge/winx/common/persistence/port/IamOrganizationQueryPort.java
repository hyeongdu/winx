package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.IamOrganization;
import com.lge.winx.common.persistence.dto.NamePairDto;
import java.util.List;
import java.util.Optional;

public interface IamOrganizationQueryPort {

    Optional<IamOrganization> findLatestByOrganizationId(String organizationId);

    List<NamePairDto> findLatestDepartmentNamePairs();

    List<NamePairDto> findLatestSubsidiaryNamePairs();
}
