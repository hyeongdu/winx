package com.lge.winx.iam.application;

import com.lge.winx.common.application.port.LegalEntitySyncUseCase;
import com.lge.winx.common.constants.SystemConstant;
import com.lge.winx.iam.application.port.IamOrganizationQueryUseCase;
import com.lge.winx.iam.application.port.IamUserLegalEntitySyncUseCase;
import com.lge.winx.iam.persistence.entity.IamOrganization;
import com.lge.winx.iam.persistence.entity.IamUser;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class IamUserLegalEntitySyncService implements IamUserLegalEntitySyncUseCase {

    private final IamOrganizationQueryUseCase iamOrganizationQueryUseCase;
    private final LegalEntitySyncUseCase legalEntitySyncUseCase;

    @Override
    @Transactional
    public void execute(List<IamUser> targetUsers) {
        Map<String, IamOrganization> organizations = loadOrganizations(targetUsers);
        Set<String> subsidiaries = new LinkedHashSet<>();
        for (IamUser iamUser : targetUsers) {
            IamOrganization organization = organizations.get(trimToNull(iamUser.getOrganizationId()));
            if (organization == null) {
                continue;
            }
            String subsidiary = trimToNull(organization.getSubsidiary());
            if (subsidiary != null) {
                subsidiaries.add(subsidiary);
            }
        }
        for (String subsidiary : subsidiaries) {
            legalEntitySyncUseCase.sync(subsidiary, SystemConstant.SYSTEM_ID);
        }
        log.info("[IamUserLegalEntitySync] syncedCount={}", subsidiaries.size());
    }

    private Map<String, IamOrganization> loadOrganizations(List<IamUser> targetUsers) {
        Set<String> organizationIds = targetUsers.stream()
                .map(IamUser::getOrganizationId)
                .map(this::trimToNull)
                .filter(value -> value != null)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, IamOrganization> result = new LinkedHashMap<>();
        for (String organizationId : organizationIds) {
            iamOrganizationQueryUseCase.findLatestByOrganizationId(organizationId)
                    .ifPresent(item -> result.put(item.getOrganizationId(), item));
        }
        return result;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
