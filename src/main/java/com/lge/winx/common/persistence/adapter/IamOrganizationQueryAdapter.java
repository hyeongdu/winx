package com.lge.winx.common.persistence.adapter;

import com.lge.winx.common.persistence.entity.IamOrganization;
import com.lge.winx.common.persistence.port.IamOrganizationQueryPort;
import com.lge.winx.common.persistence.repository.IamOrganizationJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class IamOrganizationQueryAdapter implements IamOrganizationQueryPort {

    private final IamOrganizationJpaRepository iamOrganizationJpaRepository;

    @Override
    public Optional<IamOrganization> findLatestByOrganizationId(String organizationId) {
        if (organizationId == null || organizationId.isBlank()) {
            return Optional.empty();
        }
        return iamOrganizationJpaRepository
                .findFirstByOrganizationIdOrderByApigwTransferDateDescOrganizationIdDesc(organizationId.trim());
    }
}
