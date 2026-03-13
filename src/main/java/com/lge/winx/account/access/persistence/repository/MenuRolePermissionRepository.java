package com.lge.winx.account.access.persistence.repository;

import com.lge.winx.account.access.persistence.entity.MenuRolePermission;
import com.lge.winx.account.access.persistence.entity.MenuRolePermissionId;
import com.lge.winx.account.access.persistence.repository.projection.AccessibleMenuProjection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MenuRolePermissionRepository extends JpaRepository<MenuRolePermission, MenuRolePermissionId> {

    @Query("""
            select count(mrp) > 0
            from MenuRolePermission mrp
            join Menu m on m.code = mrp.menuCode
            where mrp.roleCode = :roleCode
              and mrp.menuCode = :menuCode
              and mrp.isAccessible = true
              and m.isActive = true
            """)
    boolean existsAccessibleActiveMenu(@Param("roleCode") String roleCode,
            @Param("menuCode") String menuCode);

    @Query("""
            select m.code as code,
                   m.name as name,
                   m.parentCode as parentCode,
                   m.level as level
            from MenuRolePermission mrp
            join Menu m on m.code = mrp.menuCode
            where mrp.roleCode = :roleCode
              and mrp.isAccessible = true
              and m.isActive = true
            order by m.level asc, m.code asc
            """)
    List<AccessibleMenuProjection> findAccessibleMenusByRoleCode(@Param("roleCode") String roleCode);
}
