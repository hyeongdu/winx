package com.lge.winx.account.access.persistence.repository;

import com.lge.winx.account.access.persistence.entity.FunctionRolePermission;
import com.lge.winx.account.access.persistence.entity.FunctionRolePermissionId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FunctionRolePermissionRepository
        extends JpaRepository<FunctionRolePermission, FunctionRolePermissionId> {

    @Query("""
            select count(frp) > 0
            from FunctionRolePermission frp
            where frp.roleCode = :roleCode
              and frp.functionCode = :functionCode
              and frp.isAccessible = true
            """)
    boolean existsAccessible(@Param("roleCode") String roleCode,
            @Param("functionCode") String functionCode);

    @Query("""
            select frp.roleCode
            from FunctionRolePermission frp
            where frp.functionCode = :functionCode
              and frp.isAccessible = true
            """)
    List<String> findAccessibleRoleCodesByFunctionCode(@Param("functionCode") String functionCode);
}
