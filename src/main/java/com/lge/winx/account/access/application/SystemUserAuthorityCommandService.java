package com.lge.winx.account.access.application;

import com.lge.winx.account.access.api.dto.UserAuthorityExcelUploadResponse;
import com.lge.winx.account.access.application.dto.CreateUserAuthorityCommand;
import com.lge.winx.account.access.application.dto.UpdateUserAuthorityCommand;
import com.lge.winx.account.access.application.dto.UserAuthorityDetailDto;
import com.lge.winx.account.access.application.dto.UserAuthorityExcelUploadRow;
import com.lge.winx.account.access.application.parse.UserAuthorityExcelParser;
import com.lge.winx.account.access.application.port.SystemUserAuthorityCommandUseCase;
import com.lge.winx.account.access.persistence.entity.SystemUserAuthority;
import com.lge.winx.account.access.persistence.port.SystemUserAuthorityCommandPort;
import com.lge.winx.account.access.persistence.port.SystemUserAuthorityQueryPort;
import com.lge.winx.account.user.application.dto.ProvisionSystemUserFromIamCommand;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.application.port.SystemUserProvisioningUseCase;
import com.lge.winx.account.user.application.port.UserQueryUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserCommandPort;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.port.BusinessCardQueryPort;
import com.lge.winx.biz.syslog.application.port.UserInformationCrudSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.UserInformationExcelSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.persistence.entity.Department;
import com.lge.winx.common.persistence.entity.LegalEntity;
import com.lge.winx.common.persistence.entity.Position;
import com.lge.winx.common.persistence.port.DepartmentQueryPort;
import com.lge.winx.common.persistence.port.LegalEntityQueryPort;
import com.lge.winx.common.persistence.port.PositionQueryPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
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
public class SystemUserAuthorityCommandService implements SystemUserAuthorityCommandUseCase {

    private static final String FLAG_Y = "Y";
    private static final String FLAG_N = "N";
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final BusinessCardQueryPort businessCardQueryPort;
    private final UserQueryUseCase userQueryUseCase;
    private final SystemUserProvisioningUseCase systemUserProvisioningUseCase;
    private final SystemUserAuthorityQueryPort userAuthorityQueryPort;
    private final SystemUserAuthorityCommandPort userAuthorityCommandPort;
    private final UserAuthorityExcelParser userAuthorityExcelParser;
    private final com.lge.winx.iam.application.port.UserAuthorityCommandUseCase userAuthorityCommandUseCase;
    private final UserCommandPort userCommandPort;
    private final DepartmentQueryPort departmentQueryPort;
    private final LegalEntityQueryPort legalEntityQueryPort;
    private final PositionQueryPort positionQueryPort;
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
        // admin 업로드는 row의 사업명을 전체 사업명과 매핑해서 row별로 처리한다.
        List<UserAuthorityExcelUploadRow> rows = parseExcelRows(file);
        Map<String, NodeBusiness> businessMap = buildBusinessMap();
        List<UserAuthorityExcelUploadResponse.ExcludedRow> excludedRows = new ArrayList<>();
        int processedRowCount = 0;

        for (UserAuthorityExcelUploadRow row : rows) {
            NodeBusiness business = resolveBusinessForAdminUpload(row, businessMap, excludedRows);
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
            log.info("===> [SystemUserAuthorityCommandService] create request. businessId={}, userCode={}, roleCode={}",
                    businessId, normalized.userCode(), normalized.roleCode());
        }

        // 기존 system_user가 없으면 IAM 기준으로 LGUser와 system_user를 함께 생성한다.
        String actorId = resolveActorId();
        SystemUserAuthority existingAuthority = resolveAuthorityForCreate(normalized.userCode(), business.getCode());
        User user = userQueryUseCase.findByUserCode(normalized.userCode())
                .orElseGet(() -> systemUserProvisioningUseCase.provisionFromIam(
                        new ProvisionSystemUserFromIamCommand(
                                normalized.userCode(),
                                normalized.email(),
                                actorId
                        )
                ));

        // USER_AUTHORITY는 생성/재활성화/수정을 하나의 upsert 흐름으로 처리한다.
        SystemUserAuthority authority = saveAuthorityForCreate(
                user, business, role, normalized.remarks(), existingAuthority, actorId);
        saveIamUserAuthority(user, authority);
        UserAuthorityDetailDto result = toDetailDto(user, authority, business, role);

        // 등록 성공 후 시스템 로그 저장
        userInformationCrudSystemLogUseCase.save(
                businessId,
                SystemLogActionTypeCode.CREATE,
                result.getUserName(),
                result.getPositionName(),
                result.getPositionNameEn()
        );

        if (log.isInfoEnabled()) {
            log.info("===> [SystemUserAuthorityCommandService] create done. businessId={}, userId={}, userCode={}, roleCode={}",
                    businessId, result.getUserId(), normalized.userCode(), role.getCode());
        }
        return result;
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'USER_INFORMATION_EDIT')")
    public UserAuthorityDetailDto updateUserAuthority(Long businessId, Long userId, UpdateUserAuthorityCommand command) {
        NodeBusiness business = findBusinessOrThrow(businessId);
        User user = userQueryUseCase.findById(userId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST, "사용자 정보를 찾을 수 없습니다."));

        // userCode + businessCode 기준으로 USER_AUTHORITY를 생성 또는 갱신한다.
        SystemUserAuthority authority = getSingleAuthorityOrThrow(user.getUserCode(), business.getCode());

        Role role = validateRoleCode(command.roleCode());
        String remarks = trimToNull(command.remarks());
        String actorId = resolveActorId();
        String responsibilityCode = business.getCode() + role.getCode();

        // secondaryEmail은 요청에 포함된 경우에만 갱신한다. 미전송 시 기존 값을 유지한다.
        boolean secondaryEmailChanged = updateSecondaryEmailIfRequested(user, command.secondaryEmail(), actorId);
        boolean authorityChanged = hasAuthorityChanges(authority, user, responsibilityCode, remarks);

        if (authorityChanged) {
            authority.setResponsibilityCode(responsibilityCode);
            authority.setEmployeeNumber(user.getEmployeeNumber());
            authority.setRemarks(remarks);
            authority.setUseFlag(FLAG_Y);
            authority.setLastUpdateDate(AppClock.nowDateTime());
            authority.setLastUpdatedByCode(actorId);

            userAuthorityCommandPort.save(authority);
            saveIamUserAuthority(user, authority);
        }

        UserAuthorityDetailDto result = toDetailDto(user, authority, business, role);

        if (authorityChanged || secondaryEmailChanged) {
            userInformationCrudSystemLogUseCase.save(
                    businessId,
                    SystemLogActionTypeCode.UPDATE,
                    result.getUserName(),
                    result.getPositionName(),
                    result.getPositionNameEn()
            );

            log.info("===> [SystemUserAuthorityCommandService] update done. businessId={}, userId={}, roleCode={}, positionNameEn={}, authorityChanged={}, secondaryEmailChanged={}, hasSecondaryEmail={}",
                    businessId, userId, role.getCode(), result.getPositionNameEn(), authorityChanged, secondaryEmailChanged, result.getSecondaryEmail() != null);
        } else {
            log.info("===> [SystemUserAuthorityCommandService] update skipped. no changes. businessId={}, userId={}, roleCode={}",
                    businessId, userId, role.getCode());
        }

        return result;
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'USER_INFORMATION_EDIT')")
    public void deleteUserAuthority(Long businessId, Long userId) {
        NodeBusiness business = findBusinessOrThrow(businessId);
        User user = userQueryUseCase.findById(userId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST, "사용자 정보를 찾을 수 없습니다."));

        // userCode + businessCode 기준으로 USER_AUTHORITY를 생성 또는 갱신한다.
        SystemUserAuthority authority = getSingleAuthorityOrThrow(user.getUserCode(), business.getCode());

        authority.setUseFlag(FLAG_N);
        authority.setEmployeeNumber(user.getEmployeeNumber());
        authority.setLastUpdateDate(AppClock.nowDateTime());
        authority.setLastUpdatedByCode(resolveActorId());

        userAuthorityCommandPort.save(authority);
        saveIamUserAuthority(user, authority);

        UserAuthorityDetailDto result = toDetailDto(user, authority, business, null);

        userInformationCrudSystemLogUseCase.save(
                businessId,
                SystemLogActionTypeCode.DELETE,
                result.getUserName(),
                result.getPositionName(),
                result.getPositionNameEn()
        );

        log.info("===> [SystemUserAuthorityCommandService] delete done. businessId={}, userId={}",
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

    private Map<String, NodeBusiness> buildBusinessMap() {
        // 사업명은 유니크하다고 보고 exact match용 맵을 구성한다.
        Map<String, NodeBusiness> result = new LinkedHashMap<>();
        for (NodeBusiness business : businessCardQueryPort.findAllBusinessesOrderByName()) {
            String normalizedName = normalizeBusinessName(business.getName());
            if (normalizedName != null) {
                result.putIfAbsent(normalizedName, business);
            }
        }
        return result;
    }

    private NodeBusiness resolveBusinessForAdminUpload(
            UserAuthorityExcelUploadRow row,
            Map<String, NodeBusiness> businessMap,
            List<UserAuthorityExcelUploadResponse.ExcludedRow> excludedRows
    ) {
        String businessName = normalizeBusinessName(row.businessName());
        if (businessName == null) {
            excludedRows.add(excludedRow(row, "BUSINESS_NAME_REQUIRED", "사업명은 필수입니다."));
            return null;
        }
        NodeBusiness business = businessMap.get(businessName);
        if (business == null) {
            excludedRows.add(excludedRow(row, "BUSINESS_NOT_FOUND", "사업명을 찾을 수 없습니다."));
            return null;
        }
        return business;
    }

    private Role resolveRoleForExcelUpload(String roleName) {
        Role role = Role.fromName(roleName);
        if (role == null) {
            return null;
        }
        return role;
    }

    private boolean tryCreateFromExcelRow(
            Long businessId,
            UserAuthorityExcelUploadRow row,
            List<UserAuthorityExcelUploadResponse.ExcludedRow> excludedRows
    ) {
        // row별 등록은 기존 단건 등록 내부 로직을 그대로 재사용한다.
        Role role = resolveRoleForExcelUpload(row.roleName());
        if (role == null) {
            excludedRows.add(excludedRow(row, "ROLE_NOT_FOUND", "역할을 찾을 수 없습니다."));
            return false;
        }
        try {
            createUserAuthorityInternal(
                    businessId,
                    new CreateUserAuthorityCommand(row.email(), role.getCode(), row.remarks())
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
            log.error("===> [SystemUserAuthorityCommandService] excel upload row failed. rowNo={}, businessName={}, email={}",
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
                row.roleName(),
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
            log.warn("===> [SystemUserAuthorityCommandService] email is blank.");
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "email must not be blank.");
        }
        if (roleCode == null) {
            log.warn("===> [SystemUserAuthorityCommandService] roleCode is blank.");
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "roleCode must not be blank.");
        }

        if (!isValidEmail(email)) {
            log.warn("===> [SystemUserAuthorityCommandService] invalid email format. email={}", email);
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_INVALID_EMAIL_FORMAT);
        }

        int atIndex = email.indexOf('@');
        String userCode = email.substring(0, atIndex).trim();
        if (userCode.isEmpty()) {
            log.warn("===> [SystemUserAuthorityCommandService] invalid email format. missing userCode. email={}", email);
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_INVALID_EMAIL_FORMAT);
        }

        return new NormalizedRequest(email, userCode, roleCode, remarks);
    }

    private boolean updateSecondaryEmailIfRequested(User user, String requestedSecondaryEmail, String actorId) {
        if (requestedSecondaryEmail == null) {
            return false;
        }

        String secondaryEmail = trimToNull(requestedSecondaryEmail);
        if (Objects.equals(user.getSecondaryEmail(), secondaryEmail)) {
            return false;
        }

        user.setSecondaryEmail(secondaryEmail);
        user.setUpdId(actorId);
        user.setUpdDtm(AppClock.nowDateTime());
        userCommandPort.save(user);

        log.info("===> [SystemUserAuthorityCommandService] secondaryEmail updated. userId={}, hasSecondaryEmail={}",
                user.getId(), secondaryEmail != null);
        return true;
    }

    private boolean hasAuthorityChanges(
            SystemUserAuthority authority,
            User user,
            String responsibilityCode,
            String remarks
    ) {
        return !Objects.equals(authority.getResponsibilityCode(), responsibilityCode)
                || !Objects.equals(authority.getEmployeeNumber(), user.getEmployeeNumber())
                || !Objects.equals(authority.getRemarks(), remarks)
                || !FLAG_Y.equals(authority.getUseFlag());
    }


    private boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email).matches();
    }

    private NodeBusiness findBusinessOrThrow(Long businessId) {
        return businessCardQueryPort.findBusinessById(businessId)
                .orElseThrow(() -> new CustomApiException(
                        BaseErrorCode.NODE_BUSINESS_NOT_FOUND,
                        "Business not found: " + businessId));
    }

    private Role validateRoleCode(String roleCode) {
        Role role = Role.fromCode(roleCode);
        if (role == null || role == Role.ADMIN) {
            log.warn("===> [SystemUserAuthorityCommandService] invalid roleCode. roleCode={}", roleCode);
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_ROLE_CODE_INVALID);
        }
        return role;
    }

    private SystemUserAuthority getSingleAuthorityOrThrow(String userCode, String businessCode) {
        List<SystemUserAuthority> authorities = userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode(
                userCode, businessCode);

        if (authorities.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "사용자 권한 정보를 찾을 수 없습니다.");
        }
        if (authorities.size() > 1) {
            log.error("===> [SystemUserAuthorityCommandService] duplicated user authority rows. userCode={}, businessCode={}, size={}",
                    userCode, businessCode, authorities.size());
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_DUPLICATE_AUTHORITY_MAPPING);
        }
        return authorities.get(0);
    }

    private SystemUserAuthority resolveAuthorityForCreate(String userCode, String businessCode) {
        List<SystemUserAuthority> authorities = userAuthorityQueryPort.findByUserCodeAndResponsibilityOptionCode(
                userCode, businessCode);

        if (authorities.size() > 1) {
            log.error("===> [SystemUserAuthorityCommandService] duplicated user authority rows. userCode={}, businessCode={}, size={}",
                    userCode, businessCode, authorities.size());
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_DUPLICATE_AUTHORITY_MAPPING);
        }

        if (authorities.isEmpty()) {
            return null;
        }

        SystemUserAuthority authority = authorities.get(0);
        if (FLAG_Y.equals(authority.getUseFlag())) {
            log.warn("===> [SystemUserAuthorityCommandService] authority already active. userCode={}, businessCode={}",
                    userCode, businessCode);
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_ALREADY_EXISTS);
        }
        return authority;
    }

    private void saveIamUserAuthority(User user, SystemUserAuthority authority) {
        // 권한 변경 이력은 IAM USER_AUTHORITY 테이블에 신규 적재한다.
        userAuthorityCommandUseCase.save(new com.lge.winx.iam.application.dto.UserAuthoritySaveCommand(
                authority.getUserCode(),
                user.getEmployeeNumber(),
                authority.getResponsibilityCode(),
                authority.getResponsibilityOptionCode(),
                authority.getUseFlag(),
                authority.getRemarks()
        ));
    }

    private SystemUserAuthority saveAuthorityForCreate(
            User user,
            NodeBusiness business,
            Role role,
            String remarks,
            SystemUserAuthority existingAuthority,
            String actorId
    ) {
        LocalDateTime now = AppClock.nowDateTime();
        String responsibilityCode = business.getCode() + role.getCode();
        SystemUserAuthority authority = existingAuthority;

        if (authority == null) {
            authority = new SystemUserAuthority();
            authority.setUserCode(user.getUserCode());
            authority.setResponsibilityOptionCode(business.getCode());
            authority.setCreationDate(now);
            authority.setCreatedByCode(actorId);

            log.info("===> [SystemUserAuthorityCommandService] create authority row. userCode={}, businessCode={}",
                    user.getUserCode(), business.getCode());
        } else {
            log.info("===> [SystemUserAuthorityCommandService] reactivate authority row. userCode={}, businessCode={}",
                    user.getUserCode(), business.getCode());
        }

        authority.setResponsibilityCode(responsibilityCode);
        authority.setEmployeeNumber(user.getEmployeeNumber());
        authority.setRemarks(remarks);
        authority.setUseFlag(FLAG_Y);
        authority.setLastUpdateDate(now);
        authority.setLastUpdatedByCode(actorId);
        return userAuthorityCommandPort.save(authority);
    }

    private UserAuthorityDetailDto toDetailDto(User user, SystemUserAuthority authority, NodeBusiness business, Role role) {
        Department department = departmentQueryPort.findByCode(user.getDepartmentCode()).orElse(null);
        LegalEntity legalEntity = legalEntityQueryPort.findByCode(user.getLegalEntityCode()).orElse(null);
        Position position = positionQueryPort.findByCode(user.getPositionCode()).orElse(null);

        return new UserAuthorityDetailDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getSecondaryEmail(),
                legalEntity != null ? legalEntity.getName() : null,
                department != null ? department.getName() : null,
                position != null ? position.getName() : null,
                position != null ? position.getNameEn() : null,
                business.getId(),
                business.getName(),
                role != null ? role.getCode() : null,
                role != null ? role.getName() : null,
                authority.getRemarks(),
                authority.getCreationDate(),
                authority.getLastUpdateDate());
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

    private record NormalizedRequest(String email, String userCode, String roleCode, String remarks) {
    }
}
