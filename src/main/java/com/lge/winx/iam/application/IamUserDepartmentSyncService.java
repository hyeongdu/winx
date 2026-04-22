package com.lge.winx.iam.application;

import com.lge.winx.common.application.port.DepartmentSyncUseCase;
import com.lge.winx.common.constants.SystemConstant;
import com.lge.winx.iam.application.port.IamOrganizationQueryUseCase;
import com.lge.winx.iam.application.port.IamUserDepartmentSyncUseCase;
import com.lge.winx.iam.persistence.entity.IamOrganization;
import com.lge.winx.iam.persistence.entity.IamUser;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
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
public class IamUserDepartmentSyncService implements IamUserDepartmentSyncUseCase {

    private final IamOrganizationQueryUseCase iamOrganizationQueryUseCase;
    private final DepartmentSyncUseCase departmentSyncUseCase;

    @Override
    @Transactional
    public void execute(List<IamUser> targetUsers) {
        Map<String, IamOrganization> organizations = loadOrganizations(targetUsers);
        // ORGANIZATION_NAME을 key로, 첫 유효 ORGANIZATION_NAME_ENG를 함께 보관해 동기화한다.
        Map<String, String> departmentNameEnMap = new LinkedHashMap<>();
        for (IamUser iamUser : targetUsers) {
            IamOrganization organization = organizations.get(trimToNull(iamUser.getOrganizationId()));
            if (organization == null) {
                continue;
            }
            String organizationName = trimToNull(organization.getOrganizationName());
            if (organizationName != null) {
                departmentNameEnMap.putIfAbsent(organizationName, trimToNull(organization.getOrganizationNameEng()));
            }
        }
        for (Map.Entry<String, String> item : departmentNameEnMap.entrySet()) {
            departmentSyncUseCase.sync(item.getKey(), item.getValue(), SystemConstant.SYSTEM_ID);
        }
        log.info("[IamUserDepartmentSync] syncedCount={}", departmentNameEnMap.size());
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
