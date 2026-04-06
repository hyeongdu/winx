package com.lge.winx.account.user.persistence.repository;

import com.lge.winx.account.user.persistence.entity.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserJpaRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String mailAddr);

    Optional<User> findByUserCode(String userCode);

    List<User> findAllByUserCodeIn(List<String> userCodes);

    @Query("select u.id from User u where lower(u.name) like lower(concat('%', :keyword, '%'))")
    List<Long> findIdsByNameContaining(@Param("keyword") String keyword);

    @Query("select u.id from User u where u.name = :name")
    List<Long> findIdsByName(@Param("name") String name);
}
