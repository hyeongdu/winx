package com.lge.winx.content.notice.persistence.repository;

import com.lge.winx.content.notice.persistence.entity.Notice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NoticeJpaRepository extends JpaRepository<Notice, Long> {

    Page<Notice> findAllByNodeBusinessId(Long nodeBusinessId, Pageable pageable);

    @Query("select distinct n from Notice n left join fetch n.rolePermissions")
    List<Notice> findAllWithRolePermissions();

    @Query("select n from Notice n left join fetch n.rolePermissions")
    List<Notice> findAllWithRolePermissionsV2();

    @Query(value = "SELECT DISTINCT n.*\n" +
            "FROM notice n\n" +
            "LEFT JOIN notice_role_permission rp\n" +
            "  ON rp.notice_id = n.id;", nativeQuery = true)
    List<Notice> findAllWithRolePermissionsV3();
}
