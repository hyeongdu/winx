package com.lge.winx.account.access.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.api.dto.UserAuthorityExcelUploadResponse;
import com.lge.winx.account.access.application.dto.CreateUserAuthorityCommand;
import com.lge.winx.account.access.application.dto.UpdateUserAuthorityCommand;
import com.lge.winx.account.access.application.dto.UserAuthorityDetailDto;
import com.lge.winx.account.access.application.dto.UserAuthorityExcelUploadRow;
import com.lge.winx.account.access.application.parse.UserAuthorityExcelParser;
import com.lge.winx.account.access.persistence.entity.SystemUserAuthority;
import com.lge.winx.account.access.persistence.port.SystemUserAuthorityCommandPort;
import com.lge.winx.account.access.persistence.port.SystemUserAuthorityQueryPort;
import com.lge.winx.account.user.application.dto.SystemUserSaveCommand;
import com.lge.winx.account.user.application.port.UserCommandUseCase;
import com.lge.winx.account.user.application.port.UserQueryUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.port.BusinessCardQueryPort;
import com.lge.winx.biz.syslog.application.port.UserInformationCrudSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.UserInformationExcelSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.persistence.entity.Department;
import com.lge.winx.iam.application.dto.LGUserSaveCommand;
import com.lge.winx.iam.application.port.IamOrganizationQueryUseCase;
import com.lge.winx.iam.application.port.IamUserQueryUseCase;
import com.lge.winx.iam.application.port.LGUserCommandUseCase;
import com.lge.winx.iam.persistence.entity.IamOrganization;
import com.lge.winx.iam.persistence.entity.IamUser;
import com.lge.winx.common.persistence.entity.LegalEntity;
import com.lge.winx.common.persistence.entity.Position;
import com.lge.winx.common.persistence.port.DepartmentCommandPort;
import com.lge.winx.common.persistence.port.DepartmentQueryPort;
import com.lge.winx.common.persistence.port.LegalEntityCommandPort;
import com.lge.winx.common.persistence.port.LegalEntityQueryPort;
import com.lge.winx.common.persistence.port.PositionCommandPort;
import com.lge.winx.common.persistence.port.PositionQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
class SystemUserAuthorityCommandServiceTest {


    @Mock
    private BusinessCardQueryPort businessCardQueryPort;
    @Mock
    private UserQueryUseCase userQueryUseCase;
    @Mock
    private UserCommandUseCase userCommandUseCase;
    @Mock
    private SystemUserAuthorityQueryPort userAuthorityQueryPort;
    @Mock
    private SystemUserAuthorityCommandPort userAuthorityCommandPort;
    @Mock
    private UserAuthorityExcelParser userAuthorityExcelParser;
    @Mock
    private IamUserQueryUseCase iamUserQueryUseCase;
    @Mock
    private IamOrganizationQueryUseCase iamOrganizationQueryUseCase;
    @Mock
    private LGUserCommandUseCase lgUserCommandUseCase;
    @Mock
    private com.lge.winx.iam.application.port.UserAuthorityCommandUseCase iamUserAuthorityCommandUseCase;
    @Mock
    private DepartmentQueryPort departmentQueryPort;
    @Mock
    private DepartmentCommandPort departmentCommandPort;
    @Mock
    private LegalEntityQueryPort legalEntityQueryPort;
    @Mock
    private LegalEntityCommandPort legalEntityCommandPort;
    @Mock
    private PositionQueryPort positionQueryPort;
    @Mock
    private PositionCommandPort positionCommandPort;
    @Mock
    private UserInformationCrudSystemLogUseCase userInformationCrudSystemLogUseCase;
    @Mock
    private UserInformationExcelSystemLogUseCase userInformationExcelSystemLogUseCase;

    @InjectMocks
    private SystemUserAuthorityCommandService userAuthorityCommandService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("기존 system_user가 있고 USER_AUTHORITY가 없으면 신규 생성하고 CREATE 로그를 남긴다")
    void createUserAuthority_createsAuthorityForExistingUserAndWritesCreateSystemLog() {
        // given
        mockCurrentUser();
        Long businessId = 1L;
        CreateUserAuthorityCommand command = new CreateUserAuthorityCommand("user1@lge.com", "05", "remark");
        NodeBusiness business = createBusiness(1L, "B001", "Business A");
        User user = createUser(101L, "user1", "User One", "user1@lge.com", "D001", "LE001", "P001");

        when(businessCardQueryPort.findBusinessById(businessId)).thenReturn(Optional.of(business));
        when(userQueryUseCase.findByUserCode("user1")).thenReturn(Optional.of(user));
        when(userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode("user1", "B001")).thenReturn(List.of());
        when(userAuthorityCommandPort.save(any(SystemUserAuthority.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(departmentQueryPort.findByCode("D001")).thenReturn(Optional.of(createDepartment("D001", "Dept A")));
        when(legalEntityQueryPort.findByCode("LE001")).thenReturn(Optional.of(createLegalEntity("LE001", "Legal A")));
        when(positionQueryPort.findByCode("P001")).thenReturn(Optional.of(createPosition("P001", "Manager", "Manager")));

        // when
        UserAuthorityDetailDto result = userAuthorityCommandService.createUserAuthority(businessId, command);

        // then
        ArgumentCaptor<SystemUserAuthority> authorityCaptor = ArgumentCaptor.forClass(SystemUserAuthority.class);
        verify(userAuthorityCommandPort).save(authorityCaptor.capture());
        SystemUserAuthority savedAuthority = authorityCaptor.getValue();

        assertThat(savedAuthority.getUserCode()).isEqualTo("user1");
        assertThat(savedAuthority.getResponsibilityOptionCode()).isEqualTo("B001");
        assertThat(savedAuthority.getResponsibilityCode()).isEqualTo("B00105");
        assertThat(savedAuthority.getUseFlag()).isEqualTo("Y");
        assertThat(savedAuthority.getRemarks()).isEqualTo("remark");

        assertThat(result.getUserId()).isEqualTo(101L);
        assertThat(result.getBusinessId()).isEqualTo(1L);
        assertThat(result.getRoleCode()).isEqualTo(Role.PMO.getCode());
        assertThat(result.getRemarks()).isEqualTo("remark");

        verify(userInformationCrudSystemLogUseCase)
                .save(1L, SystemLogActionTypeCode.CREATE, "User One", "Manager", "Manager");

        verify(userCommandUseCase, never()).save(any());
        verify(lgUserCommandUseCase, never()).save(any());
    }

    @Test
    @DisplayName("기존 USER_AUTHORITY가 useFlag=N 이면 재활성화하고 UPDATE 로그를 남긴다")
    void createUserAuthority_reactivatesInactiveAuthorityAndWritesUpdateSystemLog() {
        // given
        mockCurrentUser();
        Long businessId = 1L;
        CreateUserAuthorityCommand command = new CreateUserAuthorityCommand("user1@lge.com", "02", "reactivated");
        NodeBusiness business = createBusiness(1L, "B001", "Business A");
        User user = createUser(101L, "user1", "User One", "user1@lge.com", "D001", "LE001", "P001");

        SystemUserAuthority inactiveAuthority = new SystemUserAuthority();
        inactiveAuthority.setUserCode("user1");
        inactiveAuthority.setResponsibilityOptionCode("B001");
        inactiveAuthority.setResponsibilityCode("B00105");
        inactiveAuthority.setUseFlag("N");
        inactiveAuthority.setRemarks("old remark");

        when(businessCardQueryPort.findBusinessById(businessId)).thenReturn(Optional.of(business));
        when(userQueryUseCase.findByUserCode("user1")).thenReturn(Optional.of(user));
        when(userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode("user1", "B001"))
                .thenReturn(List.of(inactiveAuthority));
        when(userAuthorityCommandPort.save(any(SystemUserAuthority.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(departmentQueryPort.findByCode("D001")).thenReturn(Optional.of(createDepartment("D001", "Dept A")));
        when(legalEntityQueryPort.findByCode("LE001")).thenReturn(Optional.of(createLegalEntity("LE001", "Legal A")));
        when(positionQueryPort.findByCode("P001")).thenReturn(Optional.of(createPosition("P001", "Manager", "Manager")));

        // when
        UserAuthorityDetailDto result = userAuthorityCommandService.createUserAuthority(businessId, command);

        // then
        ArgumentCaptor<SystemUserAuthority> authorityCaptor = ArgumentCaptor.forClass(SystemUserAuthority.class);
        verify(userAuthorityCommandPort).save(authorityCaptor.capture());
        SystemUserAuthority savedAuthority = authorityCaptor.getValue();

        assertThat(savedAuthority.getUserCode()).isEqualTo("user1");
        assertThat(savedAuthority.getResponsibilityOptionCode()).isEqualTo("B001");
        assertThat(savedAuthority.getResponsibilityCode()).isEqualTo("B00102");
        assertThat(savedAuthority.getUseFlag()).isEqualTo("Y");
        assertThat(savedAuthority.getRemarks()).isEqualTo("reactivated");

        assertThat(result.getUserId()).isEqualTo(101L);
        assertThat(result.getRoleCode()).isEqualTo(Role.MEASURE_OWNER.getCode());
        assertThat(result.getRemarks()).isEqualTo("reactivated");

        verify(userInformationCrudSystemLogUseCase)
                .save(1L, SystemLogActionTypeCode.CREATE, "User One", "Manager", "Manager");
    }

    @Test
    @DisplayName("기존 USER_AUTHORITY가 useFlag=Y 이면 이미 등록된 권한으로 예외를 던진다")
    void createUserAuthority_throwsExceptionWhenActiveAuthorityAlreadyExists() {
        // given
        mockCurrentUser();
        Long businessId = 1L;
        CreateUserAuthorityCommand command = new CreateUserAuthorityCommand("user1@lge.com", "05", "remark");
        NodeBusiness business = createBusiness(1L, "B001", "Business A");
        User user = createUser(101L, "user1", "User One", "user1@lge.com", "D001", "LE001", "P001");

        SystemUserAuthority activeAuthority = new SystemUserAuthority();
        activeAuthority.setUserCode("user1");
        activeAuthority.setResponsibilityOptionCode("B001");
        activeAuthority.setResponsibilityCode("B00105");
        activeAuthority.setUseFlag("Y");

        when(businessCardQueryPort.findBusinessById(businessId)).thenReturn(Optional.of(business));
        when(userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode("user1", "B001"))
                .thenReturn(List.of(activeAuthority));

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> userAuthorityCommandService.createUserAuthority(businessId, command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.USER_INFORMATION_ALREADY_EXISTS);
        verify(userAuthorityCommandPort, never()).save(any());
        verify(userInformationCrudSystemLogUseCase, never()).save(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("IAM 기반 생성 시 기존 Department, LegalEntity, Position을 최신값으로 동기화한다")
    void createUserAuthority_syncsExistingDepartmentLegalEntityPositionFromIam() throws Exception {
        // given
        mockCurrentUser();
        Long businessId = 1L;
        CreateUserAuthorityCommand command = new CreateUserAuthorityCommand("newuser@lge.com", "03", "new remark");
        NodeBusiness business = createBusiness(1L, "B001", "Business A");
        IamUser iamUser = createIamUser("newuser", "New User", "EMP001", "123", "Manager", "Manager EN");
        IamOrganization organization = createIamOrganization("123", "Dept A", "Dept A ENG", "Legal A");
        Department department = createDepartment("D000001", "Dept A-old");
        department.setSortOrder(7);
        LegalEntity legalEntity = createLegalEntity("LE0001", "Legal A-old");
        legalEntity.setSortOrder(4);
        Position position = createPosition("P000001", "Manager-old", "Manager-old-en");
        position.setSortOrder(9);

        when(businessCardQueryPort.findBusinessById(businessId)).thenReturn(Optional.of(business));
        when(userQueryUseCase.findByUserCode("newuser")).thenReturn(Optional.empty());
        when(iamUserQueryUseCase.findLatestBySsoId("newuser")).thenReturn(Optional.of(iamUser));
        when(iamOrganizationQueryUseCase.findLatestByOrganizationId("123")).thenReturn(Optional.of(organization));
        when(departmentQueryPort.findByName("Dept A")).thenReturn(Optional.of(department));
        when(legalEntityQueryPort.findByName("Legal A")).thenReturn(Optional.of(legalEntity));
        when(positionQueryPort.findByName("Manager")).thenReturn(Optional.of(position));
        when(departmentCommandPort.save(any(Department.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(legalEntityCommandPort.save(any(LegalEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(positionCommandPort.save(any(Position.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(lgUserCommandUseCase.save(any(LGUserSaveCommand.class))).thenAnswer(invocation -> {
            LGUserSaveCommand commandArg = invocation.getArgument(0);
            return null;
        });
        when(userCommandUseCase.save(any(SystemUserSaveCommand.class))).thenAnswer(invocation -> {
            SystemUserSaveCommand commandArg = invocation.getArgument(0);
            User saved = new User();
            saved.setUserCode(commandArg.userCode());
            saved.setName(commandArg.name());
            saved.setEmail(commandArg.email());
            saved.setEmployeeNumber(commandArg.employeeNumber());
            saved.setDepartmentCode(commandArg.departmentCode());
            saved.setLegalEntityCode(commandArg.legalEntityCode());
            saved.setPositionCode(commandArg.positionCode());
            saved.setIsActive(commandArg.isActive());
            saved.setRegId(commandArg.regId());
            saved.setRegDtm(commandArg.regDtm());
            saved.setUpdId(commandArg.updId());
            saved.setUpdDtm(commandArg.updDtm());
            Field idField = User.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(saved, 202L);
            return saved;
        });
        when(userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode("newuser", "B001")).thenReturn(List.of());
        when(userAuthorityCommandPort.save(any(SystemUserAuthority.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(departmentQueryPort.findByCode("D000001")).thenReturn(Optional.of(department));
        when(legalEntityQueryPort.findByCode("LE0001")).thenReturn(Optional.of(legalEntity));
        when(positionQueryPort.findByCode("P000001")).thenReturn(Optional.of(position));

        // when
        UserAuthorityDetailDto result = userAuthorityCommandService.createUserAuthority(businessId, command);

        // then
        ArgumentCaptor<Department> departmentCaptor = ArgumentCaptor.forClass(Department.class);
        ArgumentCaptor<LegalEntity> legalEntityCaptor = ArgumentCaptor.forClass(LegalEntity.class);
        ArgumentCaptor<Position> positionCaptor = ArgumentCaptor.forClass(Position.class);

        verify(departmentCommandPort).save(departmentCaptor.capture());
        verify(legalEntityCommandPort).save(legalEntityCaptor.capture());
        verify(positionCommandPort).save(positionCaptor.capture());

        assertThat(departmentCaptor.getValue().getCode()).isEqualTo("D000001");
        assertThat(departmentCaptor.getValue().getName()).isEqualTo("Dept A");
        assertThat(departmentCaptor.getValue().getNameEn()).isEqualTo("Dept A ENG");
        assertThat(departmentCaptor.getValue().getIsActive()).isTrue();
        assertThat(departmentCaptor.getValue().getUpdId()).isEqualTo("999");

        assertThat(legalEntityCaptor.getValue().getCode()).isEqualTo("LE0001");
        assertThat(legalEntityCaptor.getValue().getName()).isEqualTo("Legal A");
        assertThat(legalEntityCaptor.getValue().getNameEn()).isEqualTo("Legal A");
        assertThat(legalEntityCaptor.getValue().getIsActive()).isTrue();
        assertThat(legalEntityCaptor.getValue().getUpdId()).isEqualTo("999");

        assertThat(positionCaptor.getValue().getCode()).isEqualTo("P000001");
        assertThat(positionCaptor.getValue().getName()).isEqualTo("Manager");
        assertThat(positionCaptor.getValue().getNameEn()).isEqualTo("Manager EN");
        assertThat(positionCaptor.getValue().getIsActive()).isTrue();
        assertThat(positionCaptor.getValue().getUpdId()).isEqualTo("999");

        assertThat(result.getUserId()).isEqualTo(202L);
        assertThat(result.getUserName()).isEqualTo("New User");
        assertThat(result.getRoleCode()).isEqualTo(Role.MODULE_CONTROLLER.getCode());
    }

    @Test
    @DisplayName("IAM 기반 생성 시 Department, LegalEntity, Position이 없으면 규칙에 맞는 code로 생성한다")
    void createUserAuthority_createsDepartmentLegalEntityPositionWithGeneratedCodes() throws Exception {
        // given
        mockCurrentUser();
        Long businessId = 1L;
        CreateUserAuthorityCommand command = new CreateUserAuthorityCommand("fresh@lge.com", "03", "new remark");
        NodeBusiness business = createBusiness(1L, "B001", "Business A");
        IamUser iamUser = createIamUser("fresh", "Fresh User", "EMP009", "456", "Senior Manager", "Senior Manager EN");
        IamOrganization organization = createIamOrganization("456", "Dept B", "Dept B ENG", "Legal B");

        when(businessCardQueryPort.findBusinessById(businessId)).thenReturn(Optional.of(business));
        when(userQueryUseCase.findByUserCode("fresh")).thenReturn(Optional.empty());
        when(iamUserQueryUseCase.findLatestBySsoId("fresh")).thenReturn(Optional.of(iamUser));
        when(iamOrganizationQueryUseCase.findLatestByOrganizationId("456")).thenReturn(Optional.of(organization));
        when(departmentQueryPort.findByName("Dept B")).thenReturn(Optional.empty());
        when(legalEntityQueryPort.findByName("Legal B")).thenReturn(Optional.empty());
        when(positionQueryPort.findByName("Senior Manager")).thenReturn(Optional.empty());
        when(departmentQueryPort.findTopByCodePrefix("D")).thenReturn(Optional.empty());
        when(legalEntityQueryPort.findTopByCodePrefix("LE")).thenReturn(Optional.empty());
        when(positionQueryPort.findTopByCodePrefix("P")).thenReturn(Optional.empty());
        when(departmentCommandPort.save(any(Department.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(legalEntityCommandPort.save(any(LegalEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(positionCommandPort.save(any(Position.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(lgUserCommandUseCase.save(any(LGUserSaveCommand.class))).thenAnswer(invocation -> null);
        when(userCommandUseCase.save(any(SystemUserSaveCommand.class))).thenAnswer(invocation -> {
            SystemUserSaveCommand commandArg = invocation.getArgument(0);
            User saved = new User();
            saved.setUserCode(commandArg.userCode());
            saved.setName(commandArg.name());
            saved.setEmail(commandArg.email());
            saved.setEmployeeNumber(commandArg.employeeNumber());
            saved.setDepartmentCode(commandArg.departmentCode());
            saved.setLegalEntityCode(commandArg.legalEntityCode());
            saved.setPositionCode(commandArg.positionCode());
            saved.setIsActive(commandArg.isActive());
            saved.setRegId(commandArg.regId());
            saved.setRegDtm(commandArg.regDtm());
            saved.setUpdId(commandArg.updId());
            saved.setUpdDtm(commandArg.updDtm());
            Field idField = User.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(saved, 303L);
            return saved;
        });
        when(userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode("fresh", "B001")).thenReturn(List.of());
        when(userAuthorityCommandPort.save(any(SystemUserAuthority.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(departmentQueryPort.findByCode("D000001")).thenReturn(Optional.of(createDepartment("D000001", "Dept B")));
        when(legalEntityQueryPort.findByCode("LE0001")).thenReturn(Optional.of(createLegalEntity("LE0001", "Legal B")));
        when(positionQueryPort.findByCode("P000001")).thenReturn(Optional.of(createPosition("P000001", "Senior Manager", "Senior Manager EN")));

        // when
        UserAuthorityDetailDto result = userAuthorityCommandService.createUserAuthority(businessId, command);

        // then
        ArgumentCaptor<Department> departmentCaptor = ArgumentCaptor.forClass(Department.class);
        ArgumentCaptor<LegalEntity> legalEntityCaptor = ArgumentCaptor.forClass(LegalEntity.class);
        ArgumentCaptor<Position> positionCaptor = ArgumentCaptor.forClass(Position.class);
        ArgumentCaptor<LGUserSaveCommand> lgUserCaptor = ArgumentCaptor.forClass(LGUserSaveCommand.class);

        verify(departmentCommandPort).save(departmentCaptor.capture());
        verify(legalEntityCommandPort).save(legalEntityCaptor.capture());
        verify(positionCommandPort).save(positionCaptor.capture());
        verify(lgUserCommandUseCase).save(lgUserCaptor.capture());

        assertThat(departmentCaptor.getValue().getCode()).isEqualTo("D000001");
        assertThat(departmentCaptor.getValue().getRegId()).isEqualTo("999");
        assertThat(departmentCaptor.getValue().getUpdId()).isNull();

        assertThat(legalEntityCaptor.getValue().getCode()).isEqualTo("LE0001");
        assertThat(legalEntityCaptor.getValue().getRegId()).isEqualTo("999");
        assertThat(legalEntityCaptor.getValue().getUpdId()).isNull();

        assertThat(positionCaptor.getValue().getCode()).isEqualTo("P000001");
        assertThat(positionCaptor.getValue().getNameEn()).isEqualTo("Senior Manager EN");
        assertThat(positionCaptor.getValue().getUpdId()).isNull();

        assertThat(lgUserCaptor.getValue().userCode()).isEqualTo("fresh");
        assertThat(lgUserCaptor.getValue().ssoUserId()).isEqualTo("fresh");
        assertThat(lgUserCaptor.getValue().employeeNo()).isEqualTo("EMP009");

        assertThat(result.getUserId()).isEqualTo(303L);
        assertThat(result.getUserName()).isEqualTo("Fresh User");
        assertThat(result.getRoleCode()).isEqualTo(Role.MODULE_CONTROLLER.getCode());
    }

    @Test
    @DisplayName("이메일 형식이 올바르지 않으면 예외를 던진다")
    void createUserAuthority_throwsExceptionWhenEmailFormatIsInvalid() {
        // given
        mockCurrentUser();
        CreateUserAuthorityCommand command = new CreateUserAuthorityCommand("invalid-email", "05", "remark");

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> userAuthorityCommandService.createUserAuthority(1L, command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.USER_INFORMATION_INVALID_EMAIL_FORMAT);
        verify(businessCardQueryPort, never()).findBusinessById(any());
    }

    @Test
    @DisplayName("허용되지 않은 roleCode면 예외를 던진다")
    void createUserAuthority_throwsExceptionWhenRoleCodeIsInvalid() {
        // given
        mockCurrentUser();
        Long businessId = 1L;
        CreateUserAuthorityCommand command = new CreateUserAuthorityCommand("user1@lge.com", "06", "remark");
        when(businessCardQueryPort.findBusinessById(businessId))
                .thenReturn(Optional.of(createBusiness(1L, "B001", "Business A")));

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> userAuthorityCommandService.createUserAuthority(businessId, command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.USER_INFORMATION_ROLE_CODE_INVALID);
        verify(userQueryUseCase, never()).findByUserCode(any());
    }

    @Test
    @DisplayName("동일 사용자와 사업에 대한 USER_AUTHORITY가 여러 건이면 예외를 던진다")
    void createUserAuthority_throwsExceptionWhenAuthorityRowsAreDuplicated() {
        // given
        mockCurrentUser();
        Long businessId = 1L;
        CreateUserAuthorityCommand command = new CreateUserAuthorityCommand("user1@lge.com", "05", "remark");
        NodeBusiness business = createBusiness(1L, "B001", "Business A");
        User user = createUser(101L, "user1", "User One", "user1@lge.com", "D001", "LE001", "P001");

        when(businessCardQueryPort.findBusinessById(businessId)).thenReturn(Optional.of(business));
        when(userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode("user1", "B001"))
                .thenReturn(List.of(new SystemUserAuthority(), new SystemUserAuthority()));

        // when
        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> userAuthorityCommandService.createUserAuthority(businessId, command)
        );

        // then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.USER_INFORMATION_DUPLICATE_AUTHORITY_MAPPING);
        verify(userAuthorityCommandPort, never()).save(any());
    }

    @Test
    @DisplayName("IAM 조직 ID가 숫자가 아니어도 LGUser 최소 컬럼 기준으로 정상 생성한다")
    void createUserAuthority_createsUserWhenOrganizationIdIsNotNumeric() throws Exception {
        // given
        mockCurrentUser();
        Long businessId = 1L;
        CreateUserAuthorityCommand command = new CreateUserAuthorityCommand("newuser@lge.com", "03", "remark");
        NodeBusiness business = createBusiness(1L, "B001", "Business A");
        IamUser iamUser = createIamUser("newuser", "New User", "EMP001", "NOT_NUMBER", "Manager", "Manager EN");
        IamOrganization organization = createIamOrganization("NOT_NUMBER", "Dept A", "Dept A ENG", "Legal A");
        Department department = createDepartment("D000001", "Dept A");
        LegalEntity legalEntity = createLegalEntity("LE0001", "Legal A");
        Position position = createPosition("P000001", "Manager", "Manager EN");

        when(businessCardQueryPort.findBusinessById(businessId)).thenReturn(Optional.of(business));
        when(userQueryUseCase.findByUserCode("newuser")).thenReturn(Optional.empty());
        when(iamUserQueryUseCase.findLatestBySsoId("newuser")).thenReturn(Optional.of(iamUser));
        when(iamOrganizationQueryUseCase.findLatestByOrganizationId("NOT_NUMBER")).thenReturn(Optional.of(organization));
        when(departmentQueryPort.findByName("Dept A")).thenReturn(Optional.of(department));
        when(legalEntityQueryPort.findByName("Legal A")).thenReturn(Optional.of(legalEntity));
        when(positionQueryPort.findByName("Manager")).thenReturn(Optional.of(position));
        when(departmentCommandPort.save(any(Department.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(legalEntityCommandPort.save(any(LegalEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(positionCommandPort.save(any(Position.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(lgUserCommandUseCase.save(any(LGUserSaveCommand.class))).thenAnswer(invocation -> null);
        when(userCommandUseCase.save(any(SystemUserSaveCommand.class))).thenAnswer(invocation -> {
            SystemUserSaveCommand commandArg = invocation.getArgument(0);
            User saved = new User();
            saved.setUserCode(commandArg.userCode());
            saved.setName(commandArg.name());
            saved.setEmail(commandArg.email());
            saved.setEmployeeNumber(commandArg.employeeNumber());
            saved.setDepartmentCode(commandArg.departmentCode());
            saved.setLegalEntityCode(commandArg.legalEntityCode());
            saved.setPositionCode(commandArg.positionCode());
            saved.setIsActive(commandArg.isActive());
            saved.setRegId(commandArg.regId());
            saved.setRegDtm(commandArg.regDtm());
            saved.setUpdId(commandArg.updId());
            saved.setUpdDtm(commandArg.updDtm());
            Field idField = User.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(saved, 404L);
            return saved;
        });
        when(userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode("newuser", "B001")).thenReturn(List.of());
        when(userAuthorityCommandPort.save(any(SystemUserAuthority.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(departmentQueryPort.findByCode("D000001")).thenReturn(Optional.of(department));
        when(legalEntityQueryPort.findByCode("LE0001")).thenReturn(Optional.of(legalEntity));
        when(positionQueryPort.findByCode("P000001")).thenReturn(Optional.of(position));

        // when
        UserAuthorityDetailDto result = userAuthorityCommandService.createUserAuthority(businessId, command);

        // then
        assertThat(result.getUserId()).isEqualTo(404L);
        assertThat(result.getUserName()).isEqualTo("New User");
        verify(lgUserCommandUseCase).save(any(LGUserSaveCommand.class));
        verify(userCommandUseCase).save(any(SystemUserSaveCommand.class));
    }

    @Test
    @DisplayName("Admin 엑셀 업로드는 사업명을 활성 사업과 매핑해 row별 등록하고 업로드 로그를 남긴다")
    void uploadAdminUserAuthoritiesExcel_processesRowsAndWritesExcelUploadLog() {
        // given
        mockCurrentUser();
        MultipartFile file = org.mockito.Mockito.mock(MultipartFile.class);
        List<UserAuthorityExcelUploadRow> rows = List.of(
                new UserAuthorityExcelUploadRow(2, "Business A", "user1@lge.com", "PMO", "remark"),
                new UserAuthorityExcelUploadRow(3, "Business A", "user2@lge.com", "Module Leader", "remark2")
        );
        NodeBusiness business = createBusiness(1L, "B001", "Business A");
        User user1 = createUser(101L, "user1", "User One", "user1@lge.com", "D001", "LE001", "P001");
        User user2 = createUser(102L, "user2", "User Two", "user2@lge.com", "D001", "LE001", "P001");

        when(userAuthorityExcelParser.parse(any())).thenReturn(rows);
        when(businessCardQueryPort.findAllBusinessesOrderByName()).thenReturn(List.of(business));
        when(businessCardQueryPort.findBusinessById(1L)).thenReturn(Optional.of(business));
        when(userQueryUseCase.findByUserCode("user1")).thenReturn(Optional.of(user1));
        when(userQueryUseCase.findByUserCode("user2")).thenReturn(Optional.of(user2));
        when(userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode("user1", "B001")).thenReturn(List.of());
        when(userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode("user2", "B001")).thenReturn(List.of());
        when(userAuthorityCommandPort.save(any(SystemUserAuthority.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(departmentQueryPort.findByCode("D001")).thenReturn(Optional.of(createDepartment("D001", "Dept A")));
        when(legalEntityQueryPort.findByCode("LE001")).thenReturn(Optional.of(createLegalEntity("LE001", "Legal A")));
        when(positionQueryPort.findByCode("P001")).thenReturn(Optional.of(createPosition("P001", "Manager", "Manager")));

        // when
        UserAuthorityExcelUploadResponse response = userAuthorityCommandService.uploadAdminUserAuthoritiesExcel(file);

        // then
        assertThat(response.getRequestedRowCount()).isEqualTo(2);
        assertThat(response.getEligibleRowCount()).isEqualTo(2);
        assertThat(response.getProcessedRowCount()).isEqualTo(2);
        assertThat(response.getExcludedRowCount()).isEqualTo(0);

        verify(userInformationExcelSystemLogUseCase).save(null, SystemLogActionTypeCode.EXCEL_UPLOAD);
    }

    @Test
    @DisplayName("Admin 엑셀 업로드는 이미 활성 권한이 있으면 제외 목록에 담는다")
    void uploadAdminUserAuthoritiesExcel_excludesRowWhenAuthorityAlreadyActive() {
        // given
        mockCurrentUser();
        MultipartFile file = org.mockito.Mockito.mock(MultipartFile.class);
        List<UserAuthorityExcelUploadRow> rows = List.of(
                new UserAuthorityExcelUploadRow(2, "Business A", "user1@lge.com", "PMO", "remark")
        );
        NodeBusiness business = createBusiness(1L, "B001", "Business A");
        User user = createUser(101L, "user1", "User One", "user1@lge.com", "D001", "LE001", "P001");

        SystemUserAuthority activeAuthority = new SystemUserAuthority();
        activeAuthority.setUserCode("user1");
        activeAuthority.setResponsibilityOptionCode("B001");
        activeAuthority.setUseFlag("Y");

        when(userAuthorityExcelParser.parse(any())).thenReturn(rows);
        when(businessCardQueryPort.findAllBusinessesOrderByName()).thenReturn(List.of(business));
        when(businessCardQueryPort.findBusinessById(1L)).thenReturn(Optional.of(business));
        when(userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode("user1", "B001"))
                .thenReturn(List.of(activeAuthority));

        // when
        UserAuthorityExcelUploadResponse response = userAuthorityCommandService.uploadAdminUserAuthoritiesExcel(file);

        // then
        assertThat(response.getRequestedRowCount()).isEqualTo(1);
        assertThat(response.getEligibleRowCount()).isEqualTo(0);
        assertThat(response.getProcessedRowCount()).isEqualTo(0);
        assertThat(response.getExcludedRowCount()).isEqualTo(1);
        assertThat(response.getExcludedRows().get(0).getReasonCode())
                .isEqualTo(BaseErrorCode.USER_INFORMATION_ALREADY_EXISTS.name());

        verify(userAuthorityCommandPort, never()).save(any());
        verify(userInformationExcelSystemLogUseCase).save(null, SystemLogActionTypeCode.EXCEL_UPLOAD);
    }

    @Test
    @DisplayName("updateUserAuthority 정상 동작: 역할과 비고를 수정하고 시스템 로그를 남긴다")
    void updateUserAuthority_updatesRoleAndRemarksAndWritesSystemLog() {
        // given
        mockCurrentUser();
        Long businessId = 1L;
        Long userId = 101L;
        UpdateUserAuthorityCommand command = new UpdateUserAuthorityCommand("02", "updated remark");
        NodeBusiness business = createBusiness(businessId, "B001", "Business A");
        User user = createUser(userId, "user1", "User One", "user1@lge.com", "D001", "LE001", "P001");

        SystemUserAuthority authority = new SystemUserAuthority();
        authority.setUserCode("user1");
        authority.setResponsibilityOptionCode("B001");
        authority.setResponsibilityCode("B00105");

        when(businessCardQueryPort.findBusinessById(businessId)).thenReturn(Optional.of(business));
        when(userQueryUseCase.findById(userId)).thenReturn(Optional.of(user));
        when(userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode("user1", "B001"))
                .thenReturn(List.of(authority));
        when(userAuthorityCommandPort.save(any(SystemUserAuthority.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(departmentQueryPort.findByCode("D001")).thenReturn(Optional.of(createDepartment("D001", "Dept A")));
        when(legalEntityQueryPort.findByCode("LE001")).thenReturn(Optional.of(createLegalEntity("LE001", "Legal A")));
        when(positionQueryPort.findByCode("P001")).thenReturn(Optional.of(createPosition("P001", "Manager", "Manager")));

        // when
        UserAuthorityDetailDto result = userAuthorityCommandService.updateUserAuthority(businessId, userId, command);

        // then
        ArgumentCaptor<SystemUserAuthority> authorityCaptor = ArgumentCaptor.forClass(SystemUserAuthority.class);
        verify(userAuthorityCommandPort).save(authorityCaptor.capture());
        SystemUserAuthority savedAuthority = authorityCaptor.getValue();

        assertThat(savedAuthority.getResponsibilityCode()).isEqualTo("B00102");
        assertThat(savedAuthority.getRemarks()).isEqualTo("updated remark");
        assertThat(savedAuthority.getUseFlag()).isEqualTo("Y");
        assertThat(savedAuthority.getLastUpdatedByCode()).isEqualTo("999");

        assertThat(result.getRoleCode()).isEqualTo("02");
        assertThat(result.getRemarks()).isEqualTo("updated remark");

        verify(userInformationCrudSystemLogUseCase)
                .save(1L, SystemLogActionTypeCode.UPDATE, "User One", "Manager", "Manager");
    }

    @Test
    @DisplayName("deleteUserAuthority 정상 동작: useFlag를 N으로 변경하고 시스템 로그를 남긴다")
    void deleteUserAuthority_updatesUseFlagAndWritesSystemLog() {
        // given
        mockCurrentUser();
        Long businessId = 1L;
        Long userId = 101L;
        NodeBusiness business = createBusiness(businessId, "B001", "Business A");
        User user = createUser(userId, "user1", "User One", "user1@lge.com", "D001", "LE001", "P001");

        SystemUserAuthority authority = new SystemUserAuthority();
        authority.setUserCode("user1");
        authority.setResponsibilityOptionCode("B001");
        authority.setResponsibilityCode("B00105");
        authority.setUseFlag("Y");

        when(businessCardQueryPort.findBusinessById(businessId)).thenReturn(Optional.of(business));
        when(userQueryUseCase.findById(userId)).thenReturn(Optional.of(user));
        when(userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode("user1", "B001"))
                .thenReturn(List.of(authority));
        when(userAuthorityCommandPort.save(any(SystemUserAuthority.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(positionQueryPort.findByCode("P001")).thenReturn(Optional.of(createPosition("P001", "Manager", "Manager")));

        // when
        userAuthorityCommandService.deleteUserAuthority(businessId, userId);

        // then
        ArgumentCaptor<SystemUserAuthority> authorityCaptor = ArgumentCaptor.forClass(SystemUserAuthority.class);
        verify(userAuthorityCommandPort).save(authorityCaptor.capture());
        SystemUserAuthority savedAuthority = authorityCaptor.getValue();

        assertThat(savedAuthority.getUseFlag()).isEqualTo("N");
        assertThat(savedAuthority.getLastUpdatedByCode()).isEqualTo("999");

        verify(userInformationCrudSystemLogUseCase)
                .save(1L, SystemLogActionTypeCode.DELETE, "User One", "Manager", "Manager");
    }

    @Test
    @DisplayName("Admin 엑셀 업로드는 사업명 매핑에 실패한 row를 제외 목록에 담는다")
    void uploadAdminUserAuthoritiesExcel_excludesRowWhenBusinessNameCannotBeResolved() {
        // given
        mockCurrentUser();
        MultipartFile file = org.mockito.Mockito.mock(MultipartFile.class);
        List<UserAuthorityExcelUploadRow> rows = List.of(
                new UserAuthorityExcelUploadRow(2, "Unknown Business", "user1@lge.com", "PMO", "remark")
        );

        when(userAuthorityExcelParser.parse(any())).thenReturn(rows);
        when(businessCardQueryPort.findAllBusinessesOrderByName())
                .thenReturn(List.of(createBusiness(1L, "B001", "Business A")));

        // when
        UserAuthorityExcelUploadResponse response = userAuthorityCommandService.uploadAdminUserAuthoritiesExcel(file);

        // then
        assertThat(response.getRequestedRowCount()).isEqualTo(1);
        assertThat(response.getEligibleRowCount()).isEqualTo(0);
        assertThat(response.getProcessedRowCount()).isEqualTo(0);
        assertThat(response.getExcludedRowCount()).isEqualTo(1);
        assertThat(response.getExcludedRows().get(0).getReasonCode()).isEqualTo("BUSINESS_NOT_FOUND");

        verify(userInformationExcelSystemLogUseCase).save(null, SystemLogActionTypeCode.EXCEL_UPLOAD);
        verify(userAuthorityCommandPort, never()).save(any());
    }

    @Test
    @DisplayName("Business 엑셀 업로드는 path 사업과 같은 사업명 row만 등록하고 업로드 로그를 남긴다")
    void uploadBusinessUserAuthoritiesExcel_processesOnlyMatchingBusinessRows() {
        // given
        mockCurrentUser();
        MultipartFile file = org.mockito.Mockito.mock(MultipartFile.class);
        Long businessId = 1L;
        NodeBusiness business = createBusiness(1L, "B001", "Business A");
        User user = createUser(101L, "user1", "User One", "user1@lge.com", "D001", "LE001", "P001");
        List<UserAuthorityExcelUploadRow> rows = List.of(
                new UserAuthorityExcelUploadRow(2, "Business A", "user1@lge.com", "PMO", "remark")
        );

        when(userAuthorityExcelParser.parse(any())).thenReturn(rows);
        when(businessCardQueryPort.findBusinessById(businessId)).thenReturn(Optional.of(business));
        when(userQueryUseCase.findByUserCode("user1")).thenReturn(Optional.of(user));
        when(userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode("user1", "B001")).thenReturn(List.of());
        when(userAuthorityCommandPort.save(any(SystemUserAuthority.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(departmentQueryPort.findByCode("D001")).thenReturn(Optional.of(createDepartment("D001", "Dept A")));
        when(legalEntityQueryPort.findByCode("LE001")).thenReturn(Optional.of(createLegalEntity("LE001", "Legal A")));
        when(positionQueryPort.findByCode("P001")).thenReturn(Optional.of(createPosition("P001", "Manager", "Manager")));

        // when
        UserAuthorityExcelUploadResponse response =
                userAuthorityCommandService.uploadBusinessUserAuthoritiesExcel(businessId, file);

        // then
        assertThat(response.getRequestedRowCount()).isEqualTo(1);
        assertThat(response.getEligibleRowCount()).isEqualTo(1);
        assertThat(response.getProcessedRowCount()).isEqualTo(1);
        assertThat(response.getExcludedRowCount()).isEqualTo(0);

        verify(userInformationExcelSystemLogUseCase).save(1L, SystemLogActionTypeCode.EXCEL_UPLOAD);
    }

    @Test
    @DisplayName("Business 엑셀 업로드는 path 사업과 다른 사업명 row를 제외 목록에 담는다")
    void uploadBusinessUserAuthoritiesExcel_excludesRowWhenBusinessNameMismatches() {
        // given
        mockCurrentUser();
        MultipartFile file = org.mockito.Mockito.mock(MultipartFile.class);
        Long businessId = 1L;
        NodeBusiness business = createBusiness(1L, "B001", "Business A");
        List<UserAuthorityExcelUploadRow> rows = List.of(
                new UserAuthorityExcelUploadRow(2, "Business B", "user1@lge.com", "PMO", "remark")
        );

        when(userAuthorityExcelParser.parse(any())).thenReturn(rows);
        when(businessCardQueryPort.findBusinessById(businessId)).thenReturn(Optional.of(business));

        // when
        UserAuthorityExcelUploadResponse response =
                userAuthorityCommandService.uploadBusinessUserAuthoritiesExcel(businessId, file);

        // then
        assertThat(response.getRequestedRowCount()).isEqualTo(1);
        assertThat(response.getEligibleRowCount()).isEqualTo(0);
        assertThat(response.getProcessedRowCount()).isEqualTo(0);
        assertThat(response.getExcludedRowCount()).isEqualTo(1);
        assertThat(response.getExcludedRows().get(0).getReasonCode()).isEqualTo("BUSINESS_MISMATCH");

        verify(userInformationExcelSystemLogUseCase).save(1L, SystemLogActionTypeCode.EXCEL_UPLOAD);
        verify(userAuthorityCommandPort, never()).save(any());
    }

    private void mockCurrentUser() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("999", "N/A"));
    }

    private NodeBusiness createBusiness(Long id, String code, String name) {
        NodeBusiness business = new NodeBusiness();
        business.setId(id);
        business.setCode(code);
        business.setName(name);
        return business;
    }

    private User createUser(
            Long id,
            String userCode,
            String name,
            String email,
            String departmentCode,
            String legalEntityCode,
            String positionCode
    ) {
        User user = new User();
        user.setId(id);
        user.setUserCode(userCode);
        user.setName(name);
        user.setEmail(email);
        user.setEmployeeNumber("EMP-" + userCode);
        user.setDepartmentCode(departmentCode);
        user.setLegalEntityCode(legalEntityCode);
        user.setPositionCode(positionCode);
        return user;
    }

    private Department createDepartment(String code, String name) {
        Department department = new Department();
        department.setCode(code);
        department.setName(name);
        return department;
    }

    private LegalEntity createLegalEntity(String code, String name) {
        LegalEntity legalEntity = new LegalEntity();
        legalEntity.setCode(code);
        legalEntity.setName(name);
        return legalEntity;
    }

    private Position createPosition(String code, String name, String nameEn) {
        Position position = new Position();
        position.setCode(code);
        position.setName(name);
        position.setNameEn(nameEn);
        return position;
    }

    private IamUser createIamUser(
            String ssoId,
            String name,
            String employeeNumber,
            String organizationId,
            String displayTitleKr,
            String displayTitleEn
    ) {
        IamUser iamUser = new IamUser();
        iamUser.setSsoId(ssoId);
        iamUser.setName(name);
        iamUser.setEmployeeNumber(employeeNumber);
        iamUser.setOrganizationId(organizationId);
        iamUser.setDisplayTitleKr(displayTitleKr);
        iamUser.setDisplayTitleEn(displayTitleEn);
        return iamUser;
    }

    private IamOrganization createIamOrganization(
            String organizationId,
            String organizationName,
            String organizationNameEng,
            String subsidiary
    ) {
        IamOrganization organization = new IamOrganization();
        organization.setOrganizationId(organizationId);
        organization.setOrganizationName(organizationName);
        organization.setOrganizationNameEng(organizationNameEng);
        organization.setSubsidiary(subsidiary);
        return organization;
    }
}
