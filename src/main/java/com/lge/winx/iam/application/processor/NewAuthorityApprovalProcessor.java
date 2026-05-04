package com.lge.winx.iam.application.processor;

import com.lge.winx.account.access.persistence.entity.SystemUserAuthority;
import com.lge.winx.account.access.persistence.port.SystemUserAuthorityCommandPort;
import com.lge.winx.account.access.persistence.port.SystemUserAuthorityQueryPort;
import com.lge.winx.account.user.application.dto.ProvisionSystemUserFromIamCommand;
import com.lge.winx.account.user.application.port.SystemUserProvisioningUseCase;
import com.lge.winx.account.user.application.port.UserQueryUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.iam.application.IamAuthorityApprovalProcessor;
import com.lge.winx.iam.application.dto.UserAuthoritySaveCommand;
import com.lge.winx.iam.application.port.UserAuthorityCommandUseCase;
import com.lge.winx.iam.persistence.entity.IamAuthorityApproval;
import com.lge.winx.shared.AppClock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
@Slf4j
public class NewAuthorityApprovalProcessor implements IamAuthorityApprovalProcessor {

    private static final String ACTOR_ID = "SCHEDULER";
    private static final String FLAG_Y = "Y";

    private final UserQueryUseCase userQueryUseCase;
    private final SystemUserProvisioningUseCase systemUserProvisioningUseCase;
    private final SystemUserAuthorityQueryPort systemUserAuthorityQueryPort;
    private final SystemUserAuthorityCommandPort systemUserAuthorityCommandPort;
    private final UserAuthorityCommandUseCase userAuthorityCommandUseCase;

    @Override
    public boolean supports(String respReqTypeCd) {
        return "NEW".equals(respReqTypeCd);
    }

    @Override
    public void process(IamAuthorityApproval approval) {
        String userCode = approval.getSsoId();
        LocalDateTime now = AppClock.nowDateTime();

        User user = userQueryUseCase.findByUserCode(userCode)
                .orElseGet(() -> systemUserProvisioningUseCase.provisionFromIam(
                        new ProvisionSystemUserFromIamCommand(userCode, approval.getMailAddr(), ACTOR_ID)));

        List<SystemUserAuthority> existing = systemUserAuthorityQueryPort
                .findByUserCodeAndResponsibilityOptionCode(userCode, approval.getRefRespOptCd());

        SystemUserAuthority authority;
        if (existing.isEmpty()) {
            authority = new SystemUserAuthority();
            authority.setUserCode(userCode);
            authority.setEmployeeNumber(user.getEmployeeNumber());
            authority.setResponsibilityOptionCode(approval.getRefRespOptCd());
            authority.setCreationDate(now);
            authority.setCreatedByCode(ACTOR_ID);
        } else {
            authority = existing.getFirst();
        }

        authority.setResponsibilityCode(approval.getRefRespCd());
        authority.setUseFlag(FLAG_Y);
        authority.setLastUpdateDate(now);
        authority.setLastUpdatedByCode(ACTOR_ID);
        systemUserAuthorityCommandPort.save(authority);

        userAuthorityCommandUseCase.save(new UserAuthoritySaveCommand(
                userCode,
                user.getEmployeeNumber(),
                approval.getRefRespCd(),
                approval.getRefRespOptCd(),
                FLAG_Y,
                null
        ));

        log.info("[NewAuthorityApprovalProcessor] done. userCode={}, refRespOptCd={}",
                userCode, approval.getRefRespOptCd());
    }
}
