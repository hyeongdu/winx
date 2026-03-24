package com.lge.winx.account.access.persistence.repository;

import com.lge.winx.account.access.persistence.entity.Authority;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AuthorityRepository extends JpaRepository<Authority, Integer> {

    Optional<Authority> findByResponsibilityCode(String responsibilityCode);
}
