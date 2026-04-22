package com.lge.winx.account.user.application;

import com.lge.winx.account.user.application.dto.ProvisionSystemUserFromIamCommand;
import com.lge.winx.account.user.application.dto.SystemUserSaveCommand;
import com.lge.winx.account.user.application.port.SystemUserProvisioningUseCase;
import com.lge.winx.account.user.application.port.UserCommandUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.common.application.port.DepartmentSyncUseCase;
import com.lge.winx.common.application.port.LegalEntitySyncUseCase;
import com.lge.winx.common.application.port.PositionSyncUseCase;
import com.lge.winx.common.persistence.entity.Department;
import com.lge.winx.common.persistence.entity.LegalEntity;
import com.lge.winx.common.persistence.entity.Position;
import com.lge.winx.iam.application.dto.LGUserSaveCommand;
import com.lge.winx.iam.application.port.IamOrganizationQueryUseCase;
import com.lge.winx.iam.application.port.IamUserQueryUseCase;
import com.lge.winx.iam.application.port.LGUserCommandUseCase;
import com.lge.winx.iam.persistence.entity.IamOrganization;
import com.lge.winx.iam.persistence.entity.IamUser;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class SystemUserProvisioningService implements SystemUserProvisioningUseCase {

    private static final String FLAG_Y = "Y";

    private final IamUserQueryUseCase iamUserQueryUseCase;
    private final IamOrganizationQueryUseCase iamOrganizationQueryUseCase;
    private final DepartmentSyncUseCase departmentSyncUseCase;
    private final LegalEntitySyncUseCase legalEntitySyncUseCase;
    private final PositionSyncUseCase positionSyncUseCase;
    private final LGUserCommandUseCase lgUserCommandUseCase;
    private final UserCommandUseCase userCommandUseCase;

    @Override
    public User provisionFromIam(ProvisionSystemUserFromIamCommand command) {
        // IAM 사용자/조직 원천값을 기준으로 공통 마스터를 보정한 뒤 LGUser와 system_user를 생성한다.
        IamUser iamUser = iamUserQueryUseCase.findLatestBySsoId(command.userCode())
                .orElseThrow(() -> {
                    log.warn("===> [SystemUserProvisioningService] IAM user not found. userCode={}", command.userCode());
                    return new CustomApiException(BaseErrorCode.USER_INFORMATION_IAM_USER_NOT_FOUND);
                });

        String organizationId = trimToNull(iamUser.getOrganizationId());
        IamOrganization organization = iamOrganizationQueryUseCase.findLatestByOrganizationId(organizationId)
                .orElseThrow(() -> {
                    log.warn("===> [SystemUserProvisioningService] IAM organization not found. userCode={}, organizationId={}",
                            command.userCode(), organizationId);
                    return new CustomApiException(BaseErrorCode.USER_INFORMATION_IAM_ORGANIZATION_NOT_FOUND);
                });

        Department department = departmentSyncUseCase.sync(
                organization.getOrganizationName(),
                organization.getOrganizationNameEng(),
                command.actorId()
        );
        LegalEntity legalEntity = legalEntitySyncUseCase.sync(
                organization.getSubsidiary(),
                command.actorId()
        );
        Position position = positionSyncUseCase.sync(
                iamUser.getDisplayTitleKr(),
                iamUser.getDisplayTitleEn(),
                command.actorId()
        );

        lgUserCommandUseCase.save(new LGUserSaveCommand(
                command.userCode(),
                command.userCode(),
                iamUser.getEmployeeNumber(),
                FLAG_Y
        ));

        LocalDateTime now = AppClock.nowDateTime();
        User user = userCommandUseCase.save(new SystemUserSaveCommand(
                command.userCode(),
                iamUser.getName(),
                command.email(),
                iamUser.getEmployeeNumber(),
                department.getCode(),
                legalEntity.getCode(),
                position.getCode(),
                true,
                command.actorId(),
                now,
                command.actorId(),
                now
        ));

        log.info("===> [SystemUserProvisioningService] system user created from IAM. userCode={}, organizationId={}",
                command.userCode(), organizationId);
        return user;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
