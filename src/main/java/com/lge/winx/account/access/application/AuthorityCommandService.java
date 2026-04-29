package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.port.AuthorityCommandUseCase;
import com.lge.winx.account.access.persistence.entity.Authority;
import com.lge.winx.account.access.persistence.repository.AuthorityRepository;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.shared.AppClock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class AuthorityCommandService implements AuthorityCommandUseCase {

    private static final String SYSTEM_CODE = "WINX";
    private static final String USE_FLAG_Y = "Y";
    private static final String TRANSFER_FLAG_N = "N";
    private static final String ATTRIBUTE6_BUSINESS = "BUSINESS";
    private static final String RESP_AFFILIATE_MNG_FLAG_Y = "Y";
    private static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.BASIC_ISO_DATE;
    private static final String ATTRIBUTE4_DEFAULT = "241346";

    private final AuthorityRepository authorityRepository;

    @Override
    public void createBusinessAuthorities(String businessCode, String businessName, String regId) {
        LocalDateTime now = AppClock.nowDateTime();
        String effectiveDate = now.toLocalDate().format(YYYYMMDD);

        authorityRepository.saveAll(Arrays.stream(Role.values())
                .filter(role -> role != Role.ADMIN)
                .map(role -> toAuthority(businessCode, businessName, regId, now, effectiveDate, role))
                .toList());
    }

    @Override
    public void updateBusinessAuthorities(String businessCode, String businessName, String updId) {
        LocalDateTime now = AppClock.nowDateTime();
        List<Authority> authorities = authorityRepository.findByResponsibilityOptionCode(businessCode);

        if (authorities.isEmpty()) {
            log.info("===> [AuthorityCommandService] no authority rows to update. businessCode={}, businessName={}",
                    businessCode, businessName);
            return;
        }

        // 사업명 변경 시 AUTHORITY의 사업명 표시 컬럼도 함께 갱신한다.
        for (Authority authority : authorities) {
            String roleName = resolveRoleName(authority);
            authority.setResponsibilityName(buildResponsibilityName(businessName, roleName));
            authority.setResponsibilityEngName(buildResponsibilityName(businessName, roleName));
            authority.setAttribute8(businessName);
            authority.setTransferFlag(TRANSFER_FLAG_N);
            authority.setApigwTransferFlag(TRANSFER_FLAG_N);
            authority.setLastUpdateDate(now);
            authority.setLastUpdatedByCode(updId);
        }

        authorityRepository.saveAll(authorities);

        log.info("===> [AuthorityCommandService] business authority names updated. businessCode={}, businessName={}, size={}",
                businessCode, businessName, authorities.size());
    }

    private Authority toAuthority(String businessCode, String businessName, String regId,
            LocalDateTime now, String effectiveDate, Role role) {
        Authority authority = new Authority();
        authority.setSystemCode(SYSTEM_CODE);
        authority.setResponsibilityCode(businessCode + role.getCode());
        authority.setResponsibilityOptionCode(businessCode);
        authority.setRoleCode(role.getCode());
        authority.setResponsibilityName(buildResponsibilityName(businessName, role.getName()));
        authority.setResponsibilityEngName(buildResponsibilityName(businessName, role.getName()));
        authority.setRespAffiliateMngFlag(RESP_AFFILIATE_MNG_FLAG_Y);
        authority.setDivisionCode(businessCode);
        authority.setUseFlag(USE_FLAG_Y);
        authority.setEffectiveStartYyyymmdd(effectiveDate);
        authority.setTransferFlag(TRANSFER_FLAG_N);
        authority.setApigwTransferFlag(TRANSFER_FLAG_N);
        authority.setCreationDate(now);
        authority.setCreatedByCode(regId);
        authority.setLastUpdateDate(now);
        authority.setLastUpdatedByCode(regId);
        authority.setAttribute4(ATTRIBUTE4_DEFAULT);
        authority.setAttribute6(ATTRIBUTE6_BUSINESS);
        authority.setAttribute7(businessCode);
        authority.setAttribute8(businessName);
        authority.setAttribute9(role.getCode());
        authority.setAttribute10(role.getName());
        return authority;
    }

    private String resolveRoleName(Authority authority) {
        Role role = Role.fromCode(authority.getRoleCode());
        if (role != null) {
            return role.getName();
        }
        return authority.getAttribute10();
    }

    private String buildResponsibilityName(String businessName, String roleName) {
        return businessName + " " + roleName;
    }
}
