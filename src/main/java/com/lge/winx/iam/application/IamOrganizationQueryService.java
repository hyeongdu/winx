package com.lge.winx.iam.application;

import com.lge.winx.iam.application.port.IamOrganizationQueryUseCase;
import com.lge.winx.iam.persistence.entity.IamOrganization;
import com.lge.winx.iam.persistence.port.IamOrganizationQueryPort;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class IamOrganizationQueryService implements IamOrganizationQueryUseCase {

    private final IamOrganizationQueryPort iamOrganizationQueryPort;

    @Override
    public Optional<IamOrganization> findLatestByOrganizationId(String organizationId) {
        return iamOrganizationQueryPort.findLatestByOrganizationId(organizationId);
    }

    @Override
    public List<IamOrganization> findByOrganizationIdIn(Collection<String> organizationIds) {
        return iamOrganizationQueryPort.findByOrganizationIdIn(organizationIds);
    }
}
