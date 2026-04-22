package com.lge.winx.account.user.application;

import com.lge.winx.account.user.application.port.UserQueryUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserQueryService implements UserQueryUseCase {

    private final UserQueryPort userQueryPort;

    @Override
    public Optional<User> findById(Long id) {
        return userQueryPort.findById(id);
    }

    @Override
    public Optional<User> findByUserCode(String userCode) {
        return userQueryPort.findByUserCode(userCode);
    }

    @Override
    public List<User> findByEmployeeNumberIn(Collection<String> employeeNumbers) {
        return userQueryPort.findByEmployeeNumberIn(employeeNumbers);
    }
}
