package com.lge.winx.iam.persistence.repository;

import com.lge.winx.iam.persistence.entity.UserAuthority;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAuthorityJpaRepository extends JpaRepository<UserAuthority, Long> {
}
