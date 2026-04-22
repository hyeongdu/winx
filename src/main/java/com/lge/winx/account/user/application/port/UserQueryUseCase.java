package com.lge.winx.account.user.application.port;

import com.lge.winx.account.user.persistence.entity.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserQueryUseCase {

    Optional<User> findById(Long id);

    Optional<User> findByUserCode(String userCode);

    List<User> findByEmployeeNumberIn(Collection<String> employeeNumbers);
}
