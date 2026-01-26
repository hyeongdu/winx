package com.lge.winx.account.access.persistence.repository;

import com.lge.winx.account.access.persistence.entity.Role;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RoleJpaRepository extends JpaRepository<Role, String> {
    List<Role> findByCodeIn(Collection<String> codes);
}
