package com.lge.winx.iam.persistence.adapter;

import com.lge.winx.iam.persistence.entity.IamOrganization;
import com.lge.winx.common.persistence.dto.NamePairDto;
import com.lge.winx.iam.persistence.port.IamOrganizationQueryPort;
import com.lge.winx.iam.persistence.repository.IamOrganizationJpaRepository;
import java.util.Collection;
import java.util.List;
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

    @Override
    public List<NamePairDto> findLatestDepartmentNamePairs() {
        return iamOrganizationJpaRepository.findLatestDepartmentNamePairs().stream()
                .map(item -> new NamePairDto(item.getName(), item.getNameEn()))
                .toList();
    }

    @Override
    public List<NamePairDto> findLatestSubsidiaryNamePairs() {
        return iamOrganizationJpaRepository.findLatestSubsidiaryNamePairs().stream()
                .map(item -> new NamePairDto(item.getName(), item.getNameEn()))
                .toList();
    }

    @Override
    public List<IamOrganization> findByOrganizationIdIn(Collection<String> organizationIds) {
        if (organizationIds == null || organizationIds.isEmpty()) {
            return List.of();
        }
        return iamOrganizationJpaRepository.findByOrganizationIdIn(organizationIds);
    }
}
