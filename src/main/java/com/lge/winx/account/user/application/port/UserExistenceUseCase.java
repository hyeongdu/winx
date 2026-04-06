package com.lge.winx.account.user.application.port;

import com.lge.winx.account.user.persistence.entity.User;
import java.util.Optional;
import java.util.List;

public interface UserExistenceUseCase {
    Optional<User> findById(Long id);

    List<User> findAllById(Iterable<Long> ids);

    /** 이름 완전일치로 사용자 ID 목록 조회. */
    List<Long> findIdsByName(String name);
}
