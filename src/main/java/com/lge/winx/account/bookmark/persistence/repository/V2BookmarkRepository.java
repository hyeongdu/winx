package com.lge.winx.account.bookmark.persistence.repository;

import com.lge.winx.account.bookmark.persistence.entity.V2BookmarkEntity;
import com.lge.winx.account.bookmark.persistence.repository.projection.BookmarkMenuProjection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface V2BookmarkRepository extends JpaRepository<V2BookmarkEntity, Long> {

    boolean existsByUserIdAndNodeBusinessIdAndMenuCode(String userId, Long nodeBusinessId, String menuCode);

    @Query("""
            select b.menuCode as menuCode,
                   m.name as menuName
            from V2BookmarkEntity b
            join Menu m on m.code = b.menuCode
            where b.userId = :userId
              and b.nodeBusinessId = :businessId
              and m.isActive = true
              and exists (
                    select 1
                    from MenuRolePermission mrp
                    where mrp.menuCode = b.menuCode
                      and mrp.roleCode = :roleCode
                      and mrp.isAccessible = true
              )
            order by b.regDtm desc, b.id desc
            """)
    List<BookmarkMenuProjection> findBookmarkMenus(
            @Param("userId") String userId,
            @Param("businessId") Long businessId,
            @Param("roleCode") String roleCode);

    void deleteByUserIdAndNodeBusinessIdAndMenuCode(String userId, Long nodeBusinessId, String menuCode);
}
