package com.lge.winx.iam.application;

import com.lge.winx.account.access.application.dto.AuthorityAttributeInfo;
import com.lge.winx.account.access.application.port.AuthorityQueryUseCase;
import com.lge.winx.iam.application.dto.UserAuthoritySaveCommand;
import com.lge.winx.iam.application.port.UserAuthorityCommandUseCase;
import com.lge.winx.iam.persistence.entity.UserAuthority;
import com.lge.winx.iam.persistence.port.UserAuthorityCommandPort;
import com.lge.winx.shared.AppClock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class UserAuthorityCommandService implements UserAuthorityCommandUseCase {

    private static final String SYSTEM_CODE = "WINX";
    private static final String FLAG_N = "N";

    private final UserAuthorityCommandPort userAuthorityCommandPort;
    private final AuthorityQueryUseCase authorityQueryUseCase;

    @Override
    public void save(UserAuthoritySaveCommand command) {
        LocalDateTime now = AppClock.nowDateTime();
        AuthorityAttributeInfo authorityAttributeInfo =
                authorityQueryUseCase.getAuthorityAttributeInfoByResponsibilityCode(command.responsibilityCode());

        // IAM 전달용 USER_AUTHORITY는 권한 변경 이력을 신규 row로 적재한다.
        UserAuthority entity = new UserAuthority();
        entity.setSystemCode(SYSTEM_CODE);
        entity.setUserCode(command.userCode());
        entity.setEmployeeNumber(command.employeeNumber());
        entity.setResponsibilityCode(command.responsibilityCode());
        entity.setResponsibilityOptionCode(command.responsibilityOptionCode());
        entity.setUseFlag(command.useFlag());
        entity.setRemarks(command.remarks());
        entity.setAttribute6(authorityAttributeInfo.attribute6());
        entity.setAttribute8(authorityAttributeInfo.attribute8());
        entity.setAttribute10(authorityAttributeInfo.attribute10());
        entity.setAttribute12(authorityAttributeInfo.responsibilityName());
        entity.setCreationDate(now);
        entity.setLastUpdateDate(now);
        entity.setTransferFlag(FLAG_N);
        entity.setApigwTransferFlag(FLAG_N);

        userAuthorityCommandPort.save(entity);

        log.info("===> [UserAuthorityCommandService] user authority saved. userCode={}, responsibilityOptionCode={}, useFlag={}",
                command.userCode(), command.responsibilityOptionCode(), command.useFlag());
    }
}
