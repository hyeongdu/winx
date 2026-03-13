package com.lge.winx.account.access.persistence.repository;

import com.lge.winx.account.access.persistence.entity.Menu;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MenuRepository extends JpaRepository<Menu, String> {

    boolean existsByCodeAndIsActiveTrue(String code);
}
