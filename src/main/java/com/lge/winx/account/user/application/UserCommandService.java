package com.lge.winx.account.user.application;

import com.lge.winx.account.user.application.dto.SystemUserSaveCommand;
import com.lge.winx.account.user.application.port.UserCommandUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserCommandPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserCommandService implements UserCommandUseCase {

    private final UserCommandPort userCommandPort;

    @Override
    public User save(SystemUserSaveCommand command) {
        User entity = new User();
        entity.setUserCode(command.userCode());
        entity.setName(command.name());
        entity.setEmail(command.email());
        entity.setEmployeeNumber(command.employeeNumber());
        entity.setDepartmentCode(command.departmentCode());
        entity.setLegalEntityCode(command.legalEntityCode());
        entity.setPositionCode(command.positionCode());
        entity.setIsActive(command.isActive());
        entity.setRegId(command.regId());
        entity.setRegDtm(command.regDtm());
        entity.setUpdId(command.updId());
        entity.setUpdDtm(command.updDtm());
        return userCommandPort.save(entity);
    }
}
