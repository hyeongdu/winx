package com.lge.winx.old.feature.commoncode.repository;

import com.lge.winx.old.domain.common.CommonUserPermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommonUserPermissionRepository extends JpaRepository<CommonUserPermission, Integer> {

    Optional<CommonUserPermission> findByPermissionName(String permissionName);

    Optional<CommonUserPermission> findByPermissionCode(Integer permissionCode);

    List<CommonUserPermission> findByPermissionNameIn(List<String> permissionNames);
}
