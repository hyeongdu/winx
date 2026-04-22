package com.lge.winx.iam.application;

import com.lge.winx.account.access.persistence.entity.SystemUserAuthority;
import com.lge.winx.account.access.persistence.port.SystemUserAuthorityCommandPort;
import com.lge.winx.account.access.persistence.port.SystemUserAuthorityQueryPort;
import com.lge.winx.account.user.application.port.UserQueryUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserCommandPort;
import com.lge.winx.common.constants.SystemConstant;
import com.lge.winx.common.persistence.entity.Department;
import com.lge.winx.common.persistence.entity.LegalEntity;
import com.lge.winx.common.persistence.entity.Position;
import com.lge.winx.common.persistence.port.DepartmentQueryPort;
import com.lge.winx.common.persistence.port.LegalEntityQueryPort;
import com.lge.winx.common.persistence.port.PositionQueryPort;
import com.lge.winx.iam.application.dto.LGUserSaveCommand;
import com.lge.winx.iam.application.dto.UserAuthoritySaveCommand;
import com.lge.winx.iam.application.port.IamOrganizationQueryUseCase;
import com.lge.winx.iam.application.port.IamUserSystemUserSyncUseCase;
import com.lge.winx.iam.application.port.LGUserCommandUseCase;
import com.lge.winx.iam.application.port.UserAuthorityCommandUseCase;
import com.lge.winx.iam.persistence.entity.IamOrganization;
import com.lge.winx.iam.persistence.entity.IamUser;
import com.lge.winx.iam.persistence.entity.LGUser;
import com.lge.winx.iam.persistence.port.LGUserCommandPort;
import com.lge.winx.iam.persistence.port.LGUserQueryPort;
import com.lge.winx.shared.AppClock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class IamUserSystemUserSyncService implements IamUserSystemUserSyncUseCase {

    private static final String FLAG_Y = "Y";
    private static final String FLAG_N = "N";
    private static final String REMARK_SSO_ID_CHANGED = "SSO_ID changed";

    private final IamOrganizationQueryUseCase iamOrganizationQueryUseCase;
    private final UserQueryUseCase userQueryUseCase;
    private final UserCommandPort userCommandPort;
    private final PositionQueryPort positionQueryPort;
    private final DepartmentQueryPort departmentQueryPort;
    private final LegalEntityQueryPort legalEntityQueryPort;
    private final LGUserQueryPort lgUserQueryPort;
    private final LGUserCommandPort lgUserCommandPort;
    private final LGUserCommandUseCase lgUserCommandUseCase;
    private final SystemUserAuthorityQueryPort systemUserAuthorityQueryPort;
    private final SystemUserAuthorityCommandPort systemUserAuthorityCommandPort;
    private final UserAuthorityCommandUseCase userAuthorityCommandUseCase;

    @Override
    @Transactional
    public void execute(List<IamUser> targetUsers) {
        // IAM_ORGANIZATION, system_user를 배치 조회해 루프 내 DB 접근을 최소화한다.
        Map<String, IamOrganization> organizationMap = loadOrganizations(targetUsers);
        Map<String, User> usersByEmployeeNo = userQueryUseCase.findByEmployeeNumberIn(extractEmployeeNumbers(targetUsers)).stream()
                .collect(Collectors.toMap(User::getEmployeeNumber, Function.identity(), (left, right) -> left));

        // 공통코드(name -> code)는 실행 중 캐시해 중복 조회를 줄인다.
        Map<String, String> positionCodeByName = new LinkedHashMap<>();
        Map<String, String> departmentCodeByName = new LinkedHashMap<>();
        Map<String, String> legalEntityCodeByName = new LinkedHashMap<>();
        int updatedCount = 0;

        for (IamUser iamUser : targetUsers) {
            String employeeNo = trimToNull(iamUser.getEmployeeNumber());
            if (employeeNo == null) {
                continue;
            }

            User user = usersByEmployeeNo.get(employeeNo);
            if (user == null) {
                continue;
            }

            IamOrganization organization = organizationMap.get(trimToNull(iamUser.getOrganizationId()));
            if (organization == null) {
                continue;
            }

            // 직급/부서/법인 코드를 이름 기준으로 해석한다.
            String nextPositionCode = resolvePositionCode(iamUser.getJobTitle(), positionCodeByName);
            String nextDepartmentCode = resolveDepartmentCode(organization.getOrganizationName(), departmentCodeByName);
            String nextLegalEntityCode = resolveLegalEntityCode(organization.getSubsidiary(), legalEntityCodeByName);
            String newSsoId = trimToNull(iamUser.getSsoId());
            String oldUserCode = trimToNull(user.getUserCode());

            // 조직 코드 변경과 SSO ID 변경을 분리 판정해 필요한 처리만 반영한다.
            boolean orgChanged = updateOrganizationCodesIfNeeded(user, nextPositionCode, nextDepartmentCode, nextLegalEntityCode);
            boolean ssoChanged = isSsoChanged(oldUserCode, newSsoId);
            if (ssoChanged) {
                migrateSso(user, oldUserCode, newSsoId, employeeNo);
            }

            if (orgChanged || ssoChanged) {
                user.setUpdId(SystemConstant.SYSTEM_ID);
                user.setUpdDtm(AppClock.nowDateTime());
                userCommandPort.save(user);
                updatedCount++;
            }
        }

        log.info("[IamUserSystemUserSync] updatedCount={}", updatedCount);
    }

    private boolean updateOrganizationCodesIfNeeded(
            User user,
            String nextPositionCode,
            String nextDepartmentCode,
            String nextLegalEntityCode
    ) {
        boolean changed = false;
        if (nextPositionCode != null && !nextPositionCode.equals(user.getPositionCode())) {
            user.setPositionCode(nextPositionCode);
            changed = true;
        }
        if (nextDepartmentCode != null && !nextDepartmentCode.equals(user.getDepartmentCode())) {
            user.setDepartmentCode(nextDepartmentCode);
            changed = true;
        }
        if (nextLegalEntityCode != null && !nextLegalEntityCode.equals(user.getLegalEntityCode())) {
            user.setLegalEntityCode(nextLegalEntityCode);
            changed = true;
        }
        return changed;
    }

    private void migrateSso(User user, String oldUserCode, String newSsoId, String employeeNo) {
        // system_user user_code를 신규 sso_id로 교체하고, 관련 테이블 이관을 함께 수행한다.
        user.setUserCode(newSsoId);
        lgUserQueryPort.findByUserCode(oldUserCode).ifPresent(this::deactivateOldLgUser);
        lgUserCommandUseCase.save(new LGUserSaveCommand(newSsoId, newSsoId, employeeNo, FLAG_Y));
        migrateAuthorities(oldUserCode, newSsoId, employeeNo);
    }

    private void deactivateOldLgUser(LGUser oldLgUser) {
        // 기존 LGUser는 비활성화 이력으로 남긴다.
        oldLgUser.setUseFlag(FLAG_N);
        oldLgUser.setLastUpdateDate(AppClock.nowDateTime());
        oldLgUser.setLastUpdatedByCode(SystemConstant.SYSTEM_ID);
        lgUserCommandPort.save(oldLgUser);
    }

    private void migrateAuthorities(String oldUserCode, String newSsoId, String employeeNo) {
        LocalDateTime now = AppClock.nowDateTime();
        List<SystemUserAuthority> oldAuthorities = systemUserAuthorityQueryPort.findByUserCode(oldUserCode);
        for (SystemUserAuthority oldAuthority : oldAuthorities) {
            // 기존 권한은 비활성화한다.
            oldAuthority.setUseFlag(FLAG_N);
            oldAuthority.setLastUpdateDate(now);
            oldAuthority.setLastUpdatedByCode(SystemConstant.SYSTEM_ID);
            systemUserAuthorityCommandPort.save(oldAuthority);

            // 신규 user_code로 동일 권한을 활성 상태로 재생성한다.
            systemUserAuthorityCommandPort.save(copyAsNewAuthority(oldAuthority, newSsoId, employeeNo, now));

            // IAM USER_AUTHORITY에는 변경 이력을 N/Y 두 건으로 남긴다.
            userAuthorityCommandUseCase.save(new UserAuthoritySaveCommand(
                    oldUserCode,
                    employeeNo,
                    oldAuthority.getResponsibilityCode(),
                    oldAuthority.getResponsibilityOptionCode(),
                    FLAG_N,
                    REMARK_SSO_ID_CHANGED
            ));
            userAuthorityCommandUseCase.save(new UserAuthoritySaveCommand(
                    newSsoId,
                    employeeNo,
                    oldAuthority.getResponsibilityCode(),
                    oldAuthority.getResponsibilityOptionCode(),
                    FLAG_Y,
                    REMARK_SSO_ID_CHANGED
            ));
        }
    }

    private SystemUserAuthority copyAsNewAuthority(
            SystemUserAuthority source,
            String userCode,
            String employeeNo,
            LocalDateTime now
    ) {
        // PK(IF_USER_RESPONSIBILITY_ID)는 비워 신규 row로 insert 되도록 한다.
        SystemUserAuthority target = new SystemUserAuthority();
        target.setUserCode(userCode);
        target.setEmployeeNumber(employeeNo);
        target.setResponsibilityCode(source.getResponsibilityCode());
        target.setResponsibilityOptionCode(source.getResponsibilityOptionCode());
        target.setUseFlag(FLAG_Y);
        target.setRemarks(source.getRemarks());
        target.setCreationDate(now);
        target.setCreatedByCode(SystemConstant.SYSTEM_ID);
        target.setLastUpdateDate(now);
        target.setLastUpdatedByCode(SystemConstant.SYSTEM_ID);
        return target;
    }

    private String resolvePositionCode(String name, Map<String, String> cache) {
        String normalizedName = trimToNull(name);
        if (normalizedName == null) {
            return null;
        }
        // 동일 이름 재조회 방지를 위해 computeIfAbsent 캐시를 사용한다.
        return cache.computeIfAbsent(normalizedName, key -> positionQueryPort.findByName(key).map(Position::getCode).orElse(null));
    }

    private String resolveDepartmentCode(String name, Map<String, String> cache) {
        String normalizedName = trimToNull(name);
        if (normalizedName == null) {
            return null;
        }
        return cache.computeIfAbsent(normalizedName, key -> departmentQueryPort.findByName(key).map(Department::getCode).orElse(null));
    }

    private String resolveLegalEntityCode(String name, Map<String, String> cache) {
        String normalizedName = trimToNull(name);
        if (normalizedName == null) {
            return null;
        }
        return cache.computeIfAbsent(normalizedName, key -> legalEntityQueryPort.findByName(key).map(LegalEntity::getCode).orElse(null));
    }

    private boolean isSsoChanged(String oldUserCode, String newSsoId) {
        return oldUserCode != null && newSsoId != null && !oldUserCode.equals(newSsoId);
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

    private Collection<String> extractEmployeeNumbers(List<IamUser> targetUsers) {
        return targetUsers.stream()
                .map(IamUser::getEmployeeNumber)
                .map(this::trimToNull)
                .filter(value -> value != null)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
