package com.lge.winx.iam.application;

import com.lge.winx.iam.application.dto.LGUserSaveCommand;
import com.lge.winx.iam.application.port.LGUserCommandUseCase;
import com.lge.winx.iam.persistence.entity.LGUser;
import com.lge.winx.iam.persistence.port.LGUserCommandPort;
import com.lge.winx.shared.AppClock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class LGUserCommandService implements LGUserCommandUseCase {

    private static final String SYSTEM_CODE = "WINX";
    private static final String FLAG_N = "N";

    private final LGUserCommandPort lgUserCommandPort;

    @Override
    public LGUser save(LGUserSaveCommand command) {
        // LGUser 저장 시 공통 시스템 값과 전송 플래그는 IAM 서비스에서 일괄 세팅한다.
        var now = AppClock.nowDateTime();
        LGUser entity = new LGUser();
        entity.setSystemCode(SYSTEM_CODE);
        entity.setUserCode(command.userCode());
        entity.setSsoUserId(command.ssoUserId());
        entity.setEmployeeNo(command.employeeNo());
        entity.setUseFlag(command.useFlag());
        entity.setCreationDate(now);
        entity.setLastUpdateDate(now);
        entity.setTransferFlag(FLAG_N);
        entity.setApigwTransferFlag(FLAG_N);
        log.info("===> [LGUserCommandService] save LGUser. userCode={}, ssoUserId={}",
                command.userCode(), command.ssoUserId());
        return lgUserCommandPort.save(entity);
    }
}
