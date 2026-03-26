package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.port.AuthorityCommandUseCase;
import com.lge.winx.account.access.persistence.entity.Authority;
import com.lge.winx.account.access.persistence.repository.AuthorityRepository;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.shared.AppClock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthorityCommandService implements AuthorityCommandUseCase {

    private static final String SYSTEM_CODE = "WINIX";
    private static final String USE_FLAG_Y = "Y";
    private static final String TRANSFER_FLAG_N = "N";
    private static final String ATTRIBUTE6_BUSINESS = "BUSINESS";
    private static final String RESP_AFFILIATE_MNG_FLAG_Y = "Y";
    private static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.BASIC_ISO_DATE;

    private final AuthorityRepository authorityRepository;

    @Override
    public void createBusinessAuthorities(String businessCode, String businessName, String regId) {
        LocalDate today = AppClock.today();
        String effectiveDate = today.format(YYYYMMDD);

        authorityRepository.saveAll(Arrays.stream(Role.values())
                .filter(role -> role != Role.ADMIN)
                .map(role -> toAuthority(businessCode, businessName, regId, today, effectiveDate, role))
                .toList());
    }

    private Authority toAuthority(String businessCode, String businessName, String regId,
            LocalDate today, String effectiveDate, Role role) {
        Authority authority = new Authority();
        authority.setSystemCode(SYSTEM_CODE);
        authority.setResponsibilityCode(businessCode + role.getCode());
        authority.setResponsibilityOptionCode(businessCode);
        authority.setRoleCode(role.getCode());
        authority.setResponsibilityName(businessName + " " + role.getName());
        authority.setResponsibilityEngName(businessName + " " + role.getName());
        authority.setRespAffiliateMngFlag(RESP_AFFILIATE_MNG_FLAG_Y);
        authority.setDivisionCode(businessCode);
        authority.setUseFlag(USE_FLAG_Y);
        authority.setEffectiveStartYyyymmdd(effectiveDate);
        authority.setTransferFlag(TRANSFER_FLAG_N);
        authority.setApigwTransferFlag(TRANSFER_FLAG_N);
        authority.setCreationDate(today);
        authority.setCreatedByCode(regId);
        authority.setLastUpdateDate(today);
        authority.setLastUpdatedByCode(regId);
        authority.setAttribute6(ATTRIBUTE6_BUSINESS);
        authority.setAttribute7(businessCode);
        authority.setAttribute8(businessName);
        authority.setAttribute9(role.getCode());
        authority.setAttribute10(role.getName());
        return authority;
    }
}
