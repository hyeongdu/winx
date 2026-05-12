package com.lge.winx.iam.application.processor;

import com.lge.winx.account.access.persistence.entity.SystemUserAuthority;
import com.lge.winx.account.access.persistence.port.SystemUserAuthorityCommandPort;
import com.lge.winx.account.access.persistence.port.SystemUserAuthorityQueryPort;
import com.lge.winx.account.user.application.port.UserQueryUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.iam.application.IamAuthorityApprovalProcessor;
import com.lge.winx.iam.application.dto.UserAuthoritySaveCommand;
import com.lge.winx.iam.application.port.UserAuthorityCommandUseCase;
import com.lge.winx.iam.persistence.entity.IamAuthorityApproval;
import com.lge.winx.shared.AppClock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
@Slf4j
public class UpdateAuthorityApprovalProcessor implements IamAuthorityApprovalProcessor {

    private static final String ACTOR_ID = "SCHEDULER";
    private static final String FLAG_Y = "Y";

    private final UserQueryUseCase userQueryUseCase;
    private final SystemUserAuthorityQueryPort systemUserAuthorityQueryPort;
    private final SystemUserAuthorityCommandPort systemUserAuthorityCommandPort;
    private final UserAuthorityCommandUseCase userAuthorityCommandUseCase;

    @Override
    public boolean supports(String respReqTypeCd) {
        return "UPDATE".equals(respReqTypeCd);
    }

    @Override
    public void process(IamAuthorityApproval approval) {
        String userCode = approval.getSsoId();

        SystemUserAuthority authority = getAuthorityOrThrow(userCode, approval.getRefRespOptCd());
        authority.setResponsibilityCode(approval.getRefRespCd());
        authority.setUseFlag(FLAG_Y);
        authority.setLastUpdateDate(AppClock.nowDateTime());
        authority.setLastUpdatedByCode(ACTOR_ID);
        systemUserAuthorityCommandPort.save(authority);

        String employeeNumber = userQueryUseCase.findByUserCode(userCode)
                .map(User::getEmployeeNumber)
                .orElse(approval.getEmpNo());

        userAuthorityCommandUseCase.save(new UserAuthoritySaveCommand(
                userCode,
                employeeNumber,
                approval.getRefRespCd(),
                approval.getRefRespOptCd(),
                FLAG_Y,
                null
        ));

        log.info("[UpdateAuthorityApprovalProcessor] done. userCode={}, refRespOptCd={}",
                userCode, approval.getRefRespOptCd());
    }

    private SystemUserAuthority getAuthorityOrThrow(String userCode, String businessCode) {
        List<SystemUserAuthority> authorities = systemUserAuthorityQueryPort
                .findByUserCodeAndResponsibilityOptionCode(userCode, businessCode);
        if (authorities.isEmpty()) {
            throw new IllegalStateException(
                    "권한을 찾을 수 없습니다. userCode=" + userCode + ", businessCode=" + businessCode);
        }
        return authorities.get(0);
    }
}
