package com.lge.winx.account.user.persistence.port;

import com.lge.winx.account.user.persistence.entity.User;
import java.util.List;
import java.util.Optional;

public interface UserQueryPort {
    Optional<User> findById(Long id);

    List<User> findAllById(Iterable<Long> ids);

    /** 이메일로 사용자 조회 (Mass Upload Measure Owner 등). */
    Optional<User> findByEmail(String email);

    Optional<User> findByUserCode(String userCode);
}
