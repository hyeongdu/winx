package com.lge.winx.account.access.application;

import com.lge.winx.account.access.api.dto.UserAuthorityExcelUploadResponse;
import com.lge.winx.account.access.application.dto.CreateUserAuthorityCommand;
import com.lge.winx.account.access.application.dto.UpdateUserAuthorityCommand;
import com.lge.winx.account.access.application.dto.UserAuthorityDetailDto;
import com.lge.winx.account.access.application.dto.UserAuthorityExcelUploadRow;
import com.lge.winx.account.access.application.parse.UserAuthorityExcelParser;
import com.lge.winx.account.access.application.port.UserAuthorityCommandUseCase;
import com.lge.winx.account.access.persistence.entity.UserAuthority;
import com.lge.winx.account.access.persistence.port.UserAuthorityCommandPort;
import com.lge.winx.account.access.persistence.port.UserAuthorityQueryPort;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserCommandPort;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.port.BusinessCardQueryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeTreeQueryPort;
import com.lge.winx.biz.syslog.application.port.UserInformationCrudSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.UserInformationExcelSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.persistence.entity.Department;
import com.lge.winx.common.persistence.entity.IamOrganization;
import com.lge.winx.common.persistence.entity.IamUser;
import com.lge.winx.common.persistence.entity.LGUser;
import com.lge.winx.common.persistence.entity.LegalEntity;
import com.lge.winx.common.persistence.entity.Position;
import com.lge.winx.common.persistence.port.ComCodeQueryPort;
import com.lge.winx.common.persistence.port.DepartmentCommandPort;
import com.lge.winx.common.persistence.port.DepartmentQueryPort;
import com.lge.winx.common.persistence.port.IamOrganizationQueryPort;
import com.lge.winx.common.persistence.port.IamUserQueryPort;
import com.lge.winx.common.persistence.port.LGUserCommandPort;
import com.lge.winx.common.persistence.port.LegalEntityCommandPort;
import com.lge.winx.common.persistence.port.LegalEntityQueryPort;
import com.lge.winx.common.persistence.port.PositionCommandPort;
import com.lge.winx.common.persistence.port.PositionQueryPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class UserAuthorityCommandService implements UserAuthorityCommandUseCase {

    private static final String SYSTEM_CODE = "WINX";
    private static final String FLAG_Y = "Y";
    private static final String FLAG_N = "N";
    private static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.BASIC_ISO_DATE;
    private static final String DEPARTMENT_CODE_PREFIX = "D";
    private static final int DEPARTMENT_CODE_DIGITS = 6;
    private static final String LEGAL_ENTITY_CODE_PREFIX = "LE";
    private static final int LEGAL_ENTITY_CODE_DIGITS = 4;
    private static final String POSITION_CODE_PREFIX = "P";
    private static final int POSITION_CODE_DIGITS = 6;

    private final NodeTreeQueryPort nodeTreeQueryPort;
    private final BusinessCardQueryPort businessCardQueryPort;
    private final UserQueryPort userQueryPort;
    private final UserCommandPort userCommandPort;
    private final UserAuthorityQueryPort userAuthorityQueryPort;
    private final UserAuthorityCommandPort userAuthorityCommandPort;
    private final UserAuthorityExcelParser userAuthorityExcelParser;
    private final IamUserQueryPort iamUserQueryPort;
    private final IamOrganizationQueryPort iamOrganizationQueryPort;
    private final LGUserCommandPort lgUserCommandPort;
    private final ComCodeQueryPort comCodeQueryPort;
    private final DepartmentQueryPort departmentQueryPort;
    private final DepartmentCommandPort departmentCommandPort;
    private final LegalEntityQueryPort legalEntityQueryPort;
    private final LegalEntityCommandPort legalEntityCommandPort;
    private final PositionQueryPort positionQueryPort;
    private final PositionCommandPort positionCommandPort;
    private final UserInformationCrudSystemLogUseCase userInformationCrudSystemLogUseCase;
    private final UserInformationExcelSystemLogUseCase userInformationExcelSystemLogUseCase;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'USER_INFORMATION_ADD')")
    public UserAuthorityDetailDto createUserAuthority(Long businessId, CreateUserAuthorityCommand command) {
        return createUserAuthorityInternal(businessId, command);
    }

    @Override
    @PreAuthorize("@authzService.isSystemAdmin()")
    public UserAuthorityExcelUploadResponse uploadAdminUserAuthoritiesExcel(MultipartFile file) {
        // admin 업로드는 row의 사업명을 활성 사업명과 매핑해서 row별로 처리한다.
        List<UserAuthorityExcelUploadRow> rows = parseExcelRows(file);
        Map<String, NodeBusiness> activeBusinessMap = buildActiveBusinessMap();
        List<UserAuthorityExcelUploadResponse.ExcludedRow> excludedRows = new ArrayList<>();
        int processedRowCount = 0;

        for (UserAuthorityExcelUploadRow row : rows) {
            NodeBusiness business = resolveBusinessForAdminUpload(row, activeBusinessMap, excludedRows);
            if (business == null) {
                continue;
            }
            if (tryCreateFromExcelRow(business.getId(), row, excludedRows)) {
                processedRowCount++;
            }
        }

        userInformationExcelSystemLogUseCase.save(null, SystemLogActionTypeCode.EXCEL_UPLOAD);
        return UserAuthorityExcelUploadResponse.of(
                rows.size(),
                processedRowCount,
                processedRowCount,
                excludedRows
        );
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'USER_INFORMATION_EXCEL_UPLOAD')")
    public UserAuthorityExcelUploadResponse uploadBusinessUserAuthoritiesExcel(Long businessId, MultipartFile file) {
        // business 업로드는 path 사업과 엑셀의 사업명이 일치하는 row만 처리한다.
        NodeBusiness targetBusiness = findBusinessOrThrow(businessId);
        List<UserAuthorityExcelUploadRow> rows = parseExcelRows(file);
        List<UserAuthorityExcelUploadResponse.ExcludedRow> excludedRows = new ArrayList<>();
        int processedRowCount = 0;

        for (UserAuthorityExcelUploadRow row : rows) {
            if (!isSameBusinessName(targetBusiness.getName(), row.businessName())) {
                excludedRows.add(excludedRow(
                        row,
                        "BUSINESS_MISMATCH",
                        "요청 사업과 엑셀 사업명이 일치하지 않습니다."
                ));
                continue;
            }
            if (tryCreateFromExcelRow(businessId, row, excludedRows)) {
                processedRowCount++;
            }
        }

        userInformationExcelSystemLogUseCase.save(businessId, SystemLogActionTypeCode.EXCEL_UPLOAD);
        return UserAuthorityExcelUploadResponse.of(
                rows.size(),
                processedRowCount,
                processedRowCount,
                excludedRows
        );
    }

    private UserAuthorityDetailDto createUserAuthorityInternal(Long businessId, CreateUserAuthorityCommand command) {
        // 입력값 정규화 후 사업/역할 검증을 먼저 수행한다.
        NormalizedRequest normalized = normalizeAndValidate(command);
        NodeBusiness business = findBusinessOrThrow(businessId);
        Role role = validateRoleCode(normalized.roleCode());

        if (log.isInfoEnabled()) {
            log.info("===> [UserAuthorityCommandService] create request. businessId={}, userCode={}, roleCode={}",
                    businessId, normalized.userCode(), normalized.roleCode());
        }

        // 기존 system_user가 없으면 IAM 기준으로 LGUser와 system_user를 함께 생성한다.
        User user = userQueryPort.findByUserCode(normalized.userCode())
                .orElseGet(() -> createSystemUserFromIam(normalized.userCode(), normalized.email()));

        // USER_AUTHORITY는 생성/재활성화/수정을 하나의 upsert 흐름으로 처리한다.
        CreateOrReactivateUserAuthorityResult createOrReactivateUserAuthorityResult = createOrReactivateUserAuthority(user, business, role, normalized.remarks());
        UserAuthority authority = createOrReactivateUserAuthorityResult.authority();
        UserAuthorityDetailDto result = toDetailDto(user, authority, business, role);
        SystemLogActionTypeCode actionType = createOrReactivateUserAuthorityResult.changeType() == UserAuthorityChangeType.CREATE
                ? SystemLogActionTypeCode.CREATE
                : SystemLogActionTypeCode.UPDATE;

        // 등록 성공 후 시스템 로그 저장
        userInformationCrudSystemLogUseCase.save(
                businessId,
                actionType,
                result.getUserName(),
                result.getPositionName(),
                resolvePositionNameEn(user.getPositionCode())
        );

        if (log.isInfoEnabled()) {
            log.info("===> [UserAuthorityCommandService] create done. businessId={}, userId={}, userCode={}, roleCode={}",
                    businessId, result.getUserId(), normalized.userCode(), role.getCode());
        }
        return result;
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'USER_INFORMATION_EDIT')")
    public UserAuthorityDetailDto updateUserAuthority(Long businessId, Long userId, UpdateUserAuthorityCommand command) {
        NodeBusiness business = findBusinessOrThrow(businessId);
        User user = userQueryPort.findById(userId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST, "사용자 정보를 찾을 수 없습니다."));

        Role role = validateRoleCode(command.roleCode());
        String remarks = trimToNull(command.remarks());

        List<UserAuthority> authorities = userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode(
                user.getUserCode(), business.getCode());

        if (authorities.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "사용자 권한 정보를 찾을 수 없습니다.");
        }
        if (authorities.size() > 1) {
            log.error("===> [UserAuthorityCommandService] duplicated user authority rows. userCode={}, businessCode={}, size={}",
                    user.getUserCode(), business.getCode(), authorities.size());
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_DUPLICATE_AUTHORITY_MAPPING);
        }

        UserAuthority authority = authorities.get(0);
        String responsibilityCode = business.getCode() + role.getCode();

        authority.setResponsibilityCode(responsibilityCode);
        authority.setRemarks(remarks);
        authority.setUseFlag(FLAG_Y);
        authority.setApigwTransferFlag(FLAG_N);
        authority.setLastUpdateDate(AppClock.nowDateTime());
        authority.setLastUpdatedByCode(resolveActorId());

        userAuthorityCommandPort.save(authority);

        UserAuthorityDetailDto result = toDetailDto(user, authority, business, role);

        userInformationCrudSystemLogUseCase.save(
                businessId,
                SystemLogActionTypeCode.UPDATE,
                result.getUserName(),
                result.getPositionName(),
                resolvePositionNameEn(user.getPositionCode())
        );

        log.info("===> [UserAuthorityCommandService] update done. businessId={}, userId={}, roleCode={}",
                businessId, userId, role.getCode());

        return result;
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'USER_INFORMATION_EDIT')")
    public void deleteUserAuthority(Long businessId, Long userId) {
        NodeBusiness business = findBusinessOrThrow(businessId);
        User user = userQueryPort.findById(userId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST, "사용자 정보를 찾을 수 없습니다."));

        List<UserAuthority> authorities = userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode(
                user.getUserCode(), business.getCode());

        if (authorities.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "사용자 권한 정보를 찾을 수 없습니다.");
        }
        if (authorities.size() > 1) {
            log.error("===> [UserAuthorityCommandService] duplicated user authority rows. userCode={}, businessCode={}, size={}",
                    user.getUserCode(), business.getCode(), authorities.size());
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_DUPLICATE_AUTHORITY_MAPPING);
        }

        UserAuthority authority = authorities.get(0);

        authority.setUseFlag(FLAG_N);
        authority.setApigwTransferFlag(FLAG_N);
        authority.setLastUpdateDate(AppClock.nowDateTime());
        authority.setLastUpdatedByCode(resolveActorId());

        userAuthorityCommandPort.save(authority);

        userInformationCrudSystemLogUseCase.save(
                businessId,
                SystemLogActionTypeCode.DELETE,
                user.getName(),
                resolvePositionName(user.getPositionCode()),
                resolvePositionNameEn(user.getPositionCode())
        );

        log.info("===> [UserAuthorityCommandService] delete done. businessId={}, userId={}",
                businessId, userId);
    }

    private List<UserAuthorityExcelUploadRow> parseExcelRows(MultipartFile file) {
        // 업로드는 전용 parser로 첫 시트의 row 정보를 읽는다.
        if (file == null || file.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Excel file is required.");
        }
        try (var inputStream = file.getInputStream()) {
            return userAuthorityExcelParser.parse(inputStream);
        } catch (IOException e) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Excel file open failed.");
        }
    }

    private Map<String, NodeBusiness> buildActiveBusinessMap() {
        // 활성 사업명은 유니크하다고 보고 exact match용 맵을 구성한다.
        Map<String, NodeBusiness> result = new LinkedHashMap<>();
        for (NodeBusiness business : businessCardQueryPort.findActiveBusinessesOrderByName()) {
            String normalizedName = normalizeBusinessName(business.getName());
            if (normalizedName != null) {
                result.putIfAbsent(normalizedName, business);
            }
        }
        return result;
    }

    private NodeBusiness resolveBusinessForAdminUpload(
            UserAuthorityExcelUploadRow row,
            Map<String, NodeBusiness> activeBusinessMap,
            List<UserAuthorityExcelUploadResponse.ExcludedRow> excludedRows
    ) {
        String businessName = normalizeBusinessName(row.businessName());
        if (businessName == null) {
            excludedRows.add(excludedRow(row, "BUSINESS_NAME_REQUIRED", "사업명은 필수입니다."));
            return null;
        }
        NodeBusiness business = activeBusinessMap.get(businessName);
        if (business == null) {
            excludedRows.add(excludedRow(row, "BUSINESS_NOT_FOUND", "활성 사업명을 찾을 수 없습니다."));
            return null;
        }
        return business;
    }

    private boolean tryCreateFromExcelRow(
            Long businessId,
            UserAuthorityExcelUploadRow row,
            List<UserAuthorityExcelUploadResponse.ExcludedRow> excludedRows
    ) {
        // row별 등록은 기존 단건 등록 내부 로직을 그대로 재사용한다.
        try {
            createUserAuthorityInternal(
                    businessId,
                    new CreateUserAuthorityCommand(row.email(), row.roleCode(), row.remarks())
            );
            return true;
        } catch (CustomApiException e) {
            excludedRows.add(excludedRow(
                    row,
                    e.getErrorCode() != null ? e.getErrorCode().name() : "INVALID_REQUEST",
                    resolveErrorMessage(e)
            ));
            return false;
        } catch (Exception e) {
            log.error("===> [UserAuthorityCommandService] excel upload row failed. rowNo={}, businessName={}, email={}",
                    row.rowNo(), row.businessName(), row.email(), e);
            excludedRows.add(excludedRow(row, "UNEXPECTED_ERROR", "등록 처리 중 오류가 발생했습니다."));
            return false;
        }
    }

    private UserAuthorityExcelUploadResponse.ExcludedRow excludedRow(
            UserAuthorityExcelUploadRow row,
            String reasonCode,
            String reasonMessage
    ) {
        return UserAuthorityExcelUploadResponse.ExcludedRow.of(
                row.rowNo(),
                row.businessName(),
                row.email(),
                row.roleCode(),
                reasonCode,
                reasonMessage
        );
    }

    private String resolveErrorMessage(CustomApiException e) {
        if (e.getMessage() != null && !e.getMessage().isBlank()) {
            return e.getMessage();
        }
        if (e.getErrorCode() != null) {
            return e.getErrorCode().getValue();
        }
        return "등록 처리 중 오류가 발생했습니다.";
    }

    private NormalizedRequest normalizeAndValidate(CreateUserAuthorityCommand command) {
        String email = trimToNull(command.email());
        String roleCode = trimToNull(command.roleCode());
        String remarks = trimToNull(command.remarks());

        if (email == null) {
            log.warn("===> [UserAuthorityCommandService] email is blank.");
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "email must not be blank.");
        }
        if (roleCode == null) {
            log.warn("===> [UserAuthorityCommandService] roleCode is blank.");
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "roleCode must not be blank.");
        }

        int atIndex = email.indexOf('@');
        if (atIndex <= 0) {
            log.warn("===> [UserAuthorityCommandService] invalid email format. email={}", email);
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_INVALID_EMAIL_FORMAT);
        }

        String userCode = email.substring(0, atIndex).trim();
        if (userCode.isEmpty()) {
            log.warn("===> [UserAuthorityCommandService] invalid email format. missing userCode. email={}", email);
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_INVALID_EMAIL_FORMAT);
        }

        return new NormalizedRequest(email, userCode, roleCode, remarks);
    }

    private NodeBusiness findBusinessOrThrow(Long businessId) {
        return nodeTreeQueryPort.findBusinessById(businessId)
                .orElseThrow(() -> new CustomApiException(
                        BaseErrorCode.NODE_BUSINESS_NOT_FOUND,
                        "Business not found: " + businessId));
    }

    private Role validateRoleCode(String roleCode) {
        Role role = Role.fromCode(roleCode);
        if (role == null || role == Role.ADMIN) {
            log.warn("===> [UserAuthorityCommandService] invalid roleCode. roleCode={}", roleCode);
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_ROLE_CODE_INVALID);
        }
        return role;
    }

    private User createSystemUserFromIam(String userCode, String email) {
        // 최신 IAM 사용자/조직 정보를 기준으로 LGUser와 system_user를 생성한다.
        IamUser iamUser = iamUserQueryPort.findLatestBySsoId(userCode)
                .orElseThrow(() -> {
                    log.warn("===> [UserAuthorityCommandService] IAM user not found. userCode={}", userCode);
                    return new CustomApiException(BaseErrorCode.USER_INFORMATION_IAM_USER_NOT_FOUND);
                });

        String organizationId = trimToNull(iamUser.getOrganizationId());
        IamOrganization organization = iamOrganizationQueryPort.findLatestByOrganizationId(organizationId)
                .orElseThrow(() -> {
                    log.warn("===> [UserAuthorityCommandService] IAM organization not found. userCode={}, organizationId={}",
                            userCode, organizationId);
                    return new CustomApiException(BaseErrorCode.USER_INFORMATION_IAM_ORGANIZATION_NOT_FOUND);
                });

        LocalDate today = AppClock.today();
        LocalDateTime now = AppClock.nowDateTime();
        String actorId = resolveActorId();
        Department department = findOrSyncDepartment(
                organization.getOrganizationName(),
                organization.getOrganizationNameEng(),
                now,
                actorId
        );
        LegalEntity legalEntity = findOrSyncLegalEntity(
                organization.getSubsidiary(),
                now,
                actorId
        );
        Position position = findOrSyncPosition(
                iamUser.getDisplayTitleKr(),
                iamUser.getDisplayTitleEn(),
                now,
                actorId
        );

        LGUser lgUser = new LGUser();
        lgUser.setSystemCode(SYSTEM_CODE);
        lgUser.setUserCode(userCode);
        lgUser.setSsoUserId(userCode);
        lgUser.setUserName(iamUser.getName());
        lgUser.setMailAddr(email);
        lgUser.setEmployeeNo(iamUser.getEmployeeNumber());
        lgUser.setOrganizationId(parseOrganizationId(organizationId));
        lgUser.setDepartmentCode(department.getCode());
        lgUser.setLegalEntityCode(legalEntity.getCode());
        lgUser.setPositionCode(position.getCode());
        lgUser.setEffectiveStartYyyymmdd(today.format(YYYYMMDD));
        lgUser.setUseFlag(FLAG_Y);
        lgUser.setCreationDate(now);
        lgUser.setLastUpdateDate(now);
        lgUser.setCreatedByCode(actorId);
        lgUser.setLastUpdatedByCode(actorId);
        lgUser.setTransferFlag(FLAG_N);
        lgUser.setApigwTransferFlag(FLAG_N);
        lgUserCommandPort.save(lgUser);

        User user = new User();
        user.setUserCode(userCode);
        user.setName(iamUser.getName());
        user.setEmail(email);
        user.setDepartmentCode(department.getCode());
        user.setLegalEntityCode(legalEntity.getCode());
        user.setPositionCode(position.getCode());
        user.setIsActive(true);
        user.setRegId(actorId);
        user.setRegDtm(now);
        user.setUpdId(actorId);
        user.setUpdDtm(now);
        userCommandPort.save(user);

        log.info("===> [UserAuthorityCommandService] system user created from IAM. userCode={}, organizationId={}",
                userCode, organizationId);
        return user;
    }

    private CreateOrReactivateUserAuthorityResult createOrReactivateUserAuthority(User user, NodeBusiness business, Role role, String remarks) {
        // userCode + businessCode 기준으로 USER_AUTHORITY를 생성 또는 갱신한다.
        List<UserAuthority> authorities = userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode(
                user.getUserCode(), business.getCode());

        if (authorities.size() > 1) {
            log.error("===> [UserAuthorityCommandService] duplicated user authority rows. userCode={}, businessCode={}, size={}",
                    user.getUserCode(), business.getCode(), authorities.size());
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_DUPLICATE_AUTHORITY_MAPPING);
        }

        LocalDate today = AppClock.today();
        LocalDateTime now = AppClock.nowDateTime();
        String actorId = resolveActorId();
        String responsibilityCode = business.getCode() + role.getCode();

        UserAuthority authority;
        UserAuthorityChangeType changeType;

        if (authorities.isEmpty()) {
            authority = new UserAuthority();
            changeType = UserAuthorityChangeType.CREATE;

            authority.setSystemCode(SYSTEM_CODE);
            authority.setUserCode(user.getUserCode());
            authority.setResponsibilityOptionCode(business.getCode());
            authority.setCreationDate(now);
            authority.setCreatedByCode(actorId);
            authority.setEffectiveStartYyyymmdd(today.format(YYYYMMDD));
            authority.setTransferFlag(FLAG_N);

            log.info("===> [UserAuthorityCommandService] create authority row. userCode={}, businessCode={}",
                    user.getUserCode(), business.getCode());
        } else {
            authority = authorities.get(0);

            if (FLAG_Y.equals(authority.getUseFlag())) {
                log.warn("===> [UserAuthorityCommandService] authority already active. userCode={}, businessCode={}",
                        user.getUserCode(), business.getCode());
                throw new CustomApiException(BaseErrorCode.USER_INFORMATION_ALREADY_EXISTS);
            }

            changeType = UserAuthorityChangeType.REACTIVATE;

            log.info("===> [UserAuthorityCommandService] reactivate authority row. userCode={}, businessCode={}",
                    user.getUserCode(), business.getCode());
        }

        authority.setResponsibilityCode(responsibilityCode);
        authority.setRemarks(remarks);
        authority.setUseFlag(FLAG_Y);
        authority.setTransferFlag(FLAG_N);
        authority.setApigwTransferFlag(FLAG_N);
        authority.setLastUpdateDate(now);
        authority.setLastUpdatedByCode(actorId);
        return new CreateOrReactivateUserAuthorityResult(userAuthorityCommandPort.save(authority), changeType);
    }

    private UserAuthorityDetailDto toDetailDto(User user, UserAuthority authority, NodeBusiness business, Role role) {
        String departmentName = resolveDepartmentName(user.getDepartmentCode());
        String legalEntityName = resolveLegalEntityName(user.getLegalEntityCode());
        String positionName = resolvePositionName(user.getPositionCode());

        return new UserAuthorityDetailDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                legalEntityName,
                departmentName,
                positionName,
                business.getId(),
                business.getName(),
                role.getCode(),
                role.getName(),
                authority.getRemarks(),
                authority.getCreationDate(),
                authority.getLastUpdateDate());
    }

    private Department findOrSyncDepartment(
            String departmentName,
            String departmentNameEn,
            LocalDateTime now,
            String actorId
    ) {
        // department는 name 기준으로 찾고, 있으면 최신 IAM 값으로 동기화하고 없으면 새로 생성한다.
        String normalizedName = trimToNull(departmentName);
        if (normalizedName == null) {
            log.warn("===> [UserAuthorityCommandService] department name is blank.");
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_DEPARTMENT_MAPPING_NOT_FOUND);
        }
        Department department = departmentQueryPort.findByName(normalizedName).orElseGet(Department::new);
        boolean isNew = department.getCode() == null;

        if (isNew) {
            int next = nextDepartmentSequence();
            department.setCode(formatCode(DEPARTMENT_CODE_PREFIX, DEPARTMENT_CODE_DIGITS, next));
            department.setSortOrder(next);
            department.setRegId(actorId);
            department.setRegDtm(now);
            department.setUpdId(null);
            department.setUpdDtm(null);
            log.info("===> [UserAuthorityCommandService] create department. code={}, name={}",
                    department.getCode(), normalizedName);
        } else {
            if (department.getSortOrder() == null) {
                department.setSortOrder(parseNumericSuffix(department.getCode(), DEPARTMENT_CODE_PREFIX));
            }
            department.setUpdId(actorId);
            department.setUpdDtm(now);
            log.info("===> [UserAuthorityCommandService] sync department. code={}, name={}",
                    department.getCode(), normalizedName);
        }

        department.setName(normalizedName);
        department.setNameEn(trimToNull(departmentNameEn));
        department.setIsActive(true);
        return departmentCommandPort.save(department);
    }

    private LegalEntity findOrSyncLegalEntity(
            String legalEntityName,
            LocalDateTime now,
            String actorId
    ) {
        // legal entity는 name 기준으로 찾고, 있으면 최신 IAM 값으로 동기화하고 없으면 새로 생성한다.
        String normalizedName = trimToNull(legalEntityName);
        if (normalizedName == null) {
            log.warn("===> [UserAuthorityCommandService] legal entity name is blank.");
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_LEGAL_ENTITY_MAPPING_NOT_FOUND);
        }
        LegalEntity legalEntity = legalEntityQueryPort.findByName(normalizedName).orElseGet(LegalEntity::new);
        boolean isNew = legalEntity.getCode() == null;

        if (isNew) {
            int next = nextLegalEntitySequence();
            legalEntity.setCode(formatCode(LEGAL_ENTITY_CODE_PREFIX, LEGAL_ENTITY_CODE_DIGITS, next));
            legalEntity.setSortOrder(next);
            legalEntity.setRegId(actorId);
            legalEntity.setRegDtm(now);
            legalEntity.setUpdId(null);
            legalEntity.setUpdDtm(null);
            log.info("===> [UserAuthorityCommandService] create legal entity. code={}, name={}",
                    legalEntity.getCode(), normalizedName);
        } else {
            if (legalEntity.getSortOrder() == null) {
                legalEntity.setSortOrder(parseNumericSuffix(legalEntity.getCode(), LEGAL_ENTITY_CODE_PREFIX));
            }
            legalEntity.setUpdId(actorId);
            legalEntity.setUpdDtm(now);
            log.info("===> [UserAuthorityCommandService] sync legal entity. code={}, name={}",
                    legalEntity.getCode(), normalizedName);
        }

        legalEntity.setName(normalizedName);
        legalEntity.setNameEn(normalizedName);
        legalEntity.setIsActive(true);
        return legalEntityCommandPort.save(legalEntity);
    }

    private Position findOrSyncPosition(
            String positionName,
            String positionNameEn,
            LocalDateTime now,
            String actorId
    ) {
        // position은 name 기준으로 찾고, 있으면 최신 IAM 값으로 동기화하고 없으면 새로 생성한다.
        String normalizedName = trimToNull(positionName);
        if (normalizedName == null) {
            log.warn("===> [UserAuthorityCommandService] position name is blank.");
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_POSITION_MAPPING_NOT_FOUND);
        }
        Position position = positionQueryPort.findByName(normalizedName).orElseGet(Position::new);
        boolean isNew = position.getCode() == null;

        if (isNew) {
            int next = nextPositionSequence();
            position.setCode(formatCode(POSITION_CODE_PREFIX, POSITION_CODE_DIGITS, next));
            position.setSortOrder(next);
            position.setRegId(actorId);
            position.setRegDtm(now);
            position.setUpdId(null);
            position.setUpdDtm(null);
            log.info("===> [UserAuthorityCommandService] create position. code={}, name={}",
                    position.getCode(), normalizedName);
        } else {
            if (position.getSortOrder() == null) {
                position.setSortOrder(parseNumericSuffix(position.getCode(), POSITION_CODE_PREFIX));
            }
            position.setUpdId(actorId);
            position.setUpdDtm(now);
            log.info("===> [UserAuthorityCommandService] sync position. code={}, name={}",
                    position.getCode(), normalizedName);
        }

        position.setName(normalizedName);
        position.setNameEn(trimToNull(positionNameEn));
        position.setIsActive(true);
        return positionCommandPort.save(position);
    }

    private String resolveDepartmentName(String departmentCode) {
        return departmentCode == null ? null
                : comCodeQueryPort.findDepartmentByCode(departmentCode).map(Department::getName).orElse(null);
    }

    private String resolveLegalEntityName(String legalEntityCode) {
        if (legalEntityCode == null) {
            return null;
        }
        List<LegalEntity> legalEntities = comCodeQueryPort.findLegalEntitiesByCodes(List.of(legalEntityCode));
        return legalEntities.isEmpty() ? null : legalEntities.get(0).getName();
    }

    private String resolvePositionName(String positionCode) {
        if (positionCode == null) {
            return null;
        }
        return comCodeQueryPort.findActivePositions().stream()
                .filter(position -> positionCode.equals(position.getCode()))
                .map(Position::getName)
                .findFirst()
                .orElse(null);
    }

    private String resolvePositionNameEn(String positionCode) {
        if (positionCode == null) {
            return null;
        }
        return comCodeQueryPort.findActivePositions().stream()
                .filter(position -> positionCode.equals(position.getCode()))
                .map(Position::getNameEn)
                .findFirst()
                .orElse(null);
    }

    private int nextDepartmentSequence() {
        return departmentQueryPort.findTopByCodePrefix(DEPARTMENT_CODE_PREFIX)
                .map(department -> parseNumericSuffix(department.getCode(), DEPARTMENT_CODE_PREFIX) + 1)
                .orElse(1);
    }

    private int nextLegalEntitySequence() {
        return legalEntityQueryPort.findTopByCodePrefix(LEGAL_ENTITY_CODE_PREFIX)
                .map(legalEntity -> parseNumericSuffix(legalEntity.getCode(), LEGAL_ENTITY_CODE_PREFIX) + 1)
                .orElse(1);
    }

    private int nextPositionSequence() {
        return positionQueryPort.findTopByCodePrefix(POSITION_CODE_PREFIX)
                .map(position -> parseNumericSuffix(position.getCode(), POSITION_CODE_PREFIX) + 1)
                .orElse(1);
    }

    private String formatCode(String prefix, int digits, int sequence) {
        return prefix + String.format("%0" + digits + "d", sequence);
    }

    private int parseNumericSuffix(String code, String prefix) {
        if (code == null || !code.startsWith(prefix)) {
            return 0;
        }
        try {
            return Integer.parseInt(code.substring(prefix.length()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private Long parseOrganizationId(String organizationId) {
        try {
            return organizationId == null ? null : Long.parseLong(organizationId.trim());
        } catch (NumberFormatException e) {
            log.warn("===> [UserAuthorityCommandService] invalid organizationId format. organizationId={}", organizationId);
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_IAM_ORGANIZATION_ID_INVALID);
        }
    }

    private String resolveActorId() {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }
        return String.valueOf(userId);
    }

    private boolean isSameBusinessName(String left, String right) {
        String normalizedLeft = normalizeBusinessName(left);
        String normalizedRight = normalizeBusinessName(right);
        return normalizedLeft != null && normalizedLeft.equals(normalizedRight);
    }

    private String normalizeBusinessName(String value) {
        return trimToNull(value);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private enum UserAuthorityChangeType {
        CREATE,
        REACTIVATE
    }

    private record CreateOrReactivateUserAuthorityResult(UserAuthority authority, UserAuthorityChangeType changeType) {
    }

    private record NormalizedRequest(String email, String userCode, String roleCode, String remarks) {
    }
}
