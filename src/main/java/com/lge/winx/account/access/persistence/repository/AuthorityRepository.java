package com.lge.winx.account.access.persistence.repository;

import com.lge.winx.account.access.persistence.entity.Authority;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthorityRepository extends JpaRepository<Authority, Integer> {

    Optional<Authority> findByResponsibilityCode(String responsibilityCode);

    List<Authority> findByResponsibilityOptionCode(String responsibilityOptionCode);
}
