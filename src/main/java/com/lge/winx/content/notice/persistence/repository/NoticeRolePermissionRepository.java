package com.lge.winx.content.notice.persistence.repository;

import com.lge.winx.content.notice.persistence.entity.NoticeRolePermission;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface NoticeRolePermissionRepository extends JpaRepository<NoticeRolePermission, Long> {

    List<NoticeRolePermission> findByNotice_IdIn(Collection<Long> noticeIds);

    @Modifying
    @Query("delete from NoticeRolePermission p where p.notice.id = :noticeId")
    void deleteAllByNoticeId(Long noticeId);
}
