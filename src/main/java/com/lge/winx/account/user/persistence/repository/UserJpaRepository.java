package com.lge.winx.account.user.persistence.repository;

import com.lge.winx.account.user.persistence.entity.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserJpaRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String mailAddr);

    Optional<User> findByUserCode(String userCode);

    List<User> findAllByUserCodeIn(List<String> userCodes);
}
