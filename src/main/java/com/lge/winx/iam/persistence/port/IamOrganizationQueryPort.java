package com.lge.winx.iam.persistence.port;

import com.lge.winx.iam.persistence.entity.IamOrganization;
import com.lge.winx.common.persistence.dto.NamePairDto;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IamOrganizationQueryPort {

    Optional<IamOrganization> findLatestByOrganizationId(String organizationId);

    List<NamePairDto> findLatestDepartmentNamePairs();

    List<NamePairDto> findLatestSubsidiaryNamePairs();

    List<IamOrganization> findByOrganizationIdIn(Collection<String> organizationIds);
}
