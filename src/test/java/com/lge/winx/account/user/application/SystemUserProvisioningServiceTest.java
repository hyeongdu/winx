package com.lge.winx.account.user.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.user.application.dto.ProvisionSystemUserFromIamCommand;
import com.lge.winx.account.user.application.dto.SystemUserSaveCommand;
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
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SystemUserProvisioningServiceTest {

    @Mock
    private IamUserQueryUseCase iamUserQueryUseCase;
    @Mock
    private IamOrganizationQueryUseCase iamOrganizationQueryUseCase;
    @Mock
    private DepartmentSyncUseCase departmentSyncUseCase;
    @Mock
    private LegalEntitySyncUseCase legalEntitySyncUseCase;
    @Mock
    private PositionSyncUseCase positionSyncUseCase;
    @Mock
    private LGUserCommandUseCase lgUserCommandUseCase;
    @Mock
    private UserCommandUseCase userCommandUseCase;

    @InjectMocks
    private SystemUserProvisioningService systemUserProvisioningService;

    @Test
    @DisplayName("IAM 사용자와 조직이 있으면 공통 마스터 보정 후 LGUser와 system_user를 생성한다")
    void provisionFromIam_savesLgUserAndSystemUser() {
        ProvisionSystemUserFromIamCommand command =
                new ProvisionSystemUserFromIamCommand("user1", "user1@lge.com", "999");
        IamUser iamUser = createIamUser("user1", "User One", "EMP001", "ORG1", "Manager", "Manager EN");
        IamOrganization organization = createIamOrganization("ORG1", "Dept A", "Dept A EN", "Legal A");
        Department department = createDepartment("D000001");
        LegalEntity legalEntity = createLegalEntity("LE0001");
        Position position = createPosition("P000001");
        User savedUser = createUser("user1", "User One", "user1@lge.com", "EMP001", "D000001", "LE0001", "P000001");

        when(iamUserQueryUseCase.findLatestBySsoId("user1")).thenReturn(Optional.of(iamUser));
        when(iamOrganizationQueryUseCase.findLatestByOrganizationId("ORG1")).thenReturn(Optional.of(organization));
        when(departmentSyncUseCase.sync("Dept A", "Dept A EN", "999")).thenReturn(department);
        when(legalEntitySyncUseCase.sync("Legal A", "999")).thenReturn(legalEntity);
        when(positionSyncUseCase.sync("Manager", "Manager EN", "999")).thenReturn(position);
        when(userCommandUseCase.save(any(SystemUserSaveCommand.class))).thenReturn(savedUser);

        User result = systemUserProvisioningService.provisionFromIam(command);

        ArgumentCaptor<LGUserSaveCommand> lgUserCaptor = ArgumentCaptor.forClass(LGUserSaveCommand.class);
        verify(lgUserCommandUseCase).save(lgUserCaptor.capture());
        assertThat(lgUserCaptor.getValue().userCode()).isEqualTo("user1");
        assertThat(lgUserCaptor.getValue().ssoUserId()).isEqualTo("user1");
        assertThat(lgUserCaptor.getValue().employeeNo()).isEqualTo("EMP001");
        assertThat(lgUserCaptor.getValue().useFlag()).isEqualTo("Y");

        ArgumentCaptor<SystemUserSaveCommand> systemUserCaptor = ArgumentCaptor.forClass(SystemUserSaveCommand.class);
        verify(userCommandUseCase).save(systemUserCaptor.capture());
        assertThat(systemUserCaptor.getValue().userCode()).isEqualTo("user1");
        assertThat(systemUserCaptor.getValue().name()).isEqualTo("User One");
        assertThat(systemUserCaptor.getValue().email()).isEqualTo("user1@lge.com");
        assertThat(systemUserCaptor.getValue().employeeNumber()).isEqualTo("EMP001");
        assertThat(systemUserCaptor.getValue().departmentCode()).isEqualTo("D000001");
        assertThat(systemUserCaptor.getValue().legalEntityCode()).isEqualTo("LE0001");
        assertThat(systemUserCaptor.getValue().positionCode()).isEqualTo("P000001");
        assertThat(systemUserCaptor.getValue().regId()).isEqualTo("999");
        assertThat(systemUserCaptor.getValue().updId()).isEqualTo("999");

        assertThat(result).isSameAs(savedUser);
    }

    @Test
    @DisplayName("IAM 사용자가 없으면 예외를 던진다")
    void provisionFromIam_throwsExceptionWhenIamUserMissing() {
        ProvisionSystemUserFromIamCommand command =
                new ProvisionSystemUserFromIamCommand("user1", "user1@lge.com", "999");
        when(iamUserQueryUseCase.findLatestBySsoId("user1")).thenReturn(Optional.empty());

        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> systemUserProvisioningService.provisionFromIam(command)
        );

        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.USER_INFORMATION_IAM_USER_NOT_FOUND);
    }

    @Test
    @DisplayName("IAM 조직이 없으면 예외를 던진다")
    void provisionFromIam_throwsExceptionWhenIamOrganizationMissing() {
        ProvisionSystemUserFromIamCommand command =
                new ProvisionSystemUserFromIamCommand("user1", "user1@lge.com", "999");
        IamUser iamUser = createIamUser("user1", "User One", "EMP001", "ORG1", "Manager", "Manager EN");

        when(iamUserQueryUseCase.findLatestBySsoId("user1")).thenReturn(Optional.of(iamUser));
        when(iamOrganizationQueryUseCase.findLatestByOrganizationId("ORG1")).thenReturn(Optional.empty());

        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> systemUserProvisioningService.provisionFromIam(command)
        );

        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.USER_INFORMATION_IAM_ORGANIZATION_NOT_FOUND);
    }

    private IamUser createIamUser(
            String ssoId,
            String name,
            String employeeNumber,
            String organizationId,
            String titleKr,
            String titleEn
    ) {
        IamUser iamUser = new IamUser();
        iamUser.setSsoId(ssoId);
        iamUser.setName(name);
        iamUser.setEmployeeNumber(employeeNumber);
        iamUser.setOrganizationId(organizationId);
        iamUser.setDisplayTitleKr(titleKr);
        iamUser.setDisplayTitleEn(titleEn);
        return iamUser;
    }

    private IamOrganization createIamOrganization(
            String organizationId,
            String organizationName,
            String organizationNameEn,
            String subsidiary
    ) {
        IamOrganization organization = new IamOrganization();
        organization.setOrganizationId(organizationId);
        organization.setOrganizationName(organizationName);
        organization.setOrganizationNameEng(organizationNameEn);
        organization.setSubsidiary(subsidiary);
        return organization;
    }

    private Department createDepartment(String code) {
        Department department = new Department();
        department.setCode(code);
        return department;
    }

    private LegalEntity createLegalEntity(String code) {
        LegalEntity legalEntity = new LegalEntity();
        legalEntity.setCode(code);
        return legalEntity;
    }

    private Position createPosition(String code) {
        Position position = new Position();
        position.setCode(code);
        return position;
    }

    private User createUser(
            String userCode,
            String name,
            String email,
            String employeeNumber,
            String departmentCode,
            String legalEntityCode,
            String positionCode
    ) {
        User user = new User();
        user.setUserCode(userCode);
        user.setName(name);
        user.setEmail(email);
        user.setEmployeeNumber(employeeNumber);
        user.setDepartmentCode(departmentCode);
        user.setLegalEntityCode(legalEntityCode);
        user.setPositionCode(positionCode);
        return user;
    }
}
