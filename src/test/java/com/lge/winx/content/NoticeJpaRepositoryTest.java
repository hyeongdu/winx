package com.lge.winx.content;

import com.lge.winx.content.notice.persistence.entity.Notice;
import com.lge.winx.content.notice.persistence.repository.NoticeJpaRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@SpringBootTest
@ActiveProfiles("local")
class NoticeJpaRepositoryTest {

    @Autowired
    private NoticeJpaRepository noticeJpaRepository;

    @PersistenceContext
    EntityManager em;


    @Test
    @Transactional(readOnly = true)
    void findAllNotices() {
//        log.info("===================================== 1번 ============================================");
//        List<Notice> all1 = noticeJpaRepository.findAll();
//        printNotices(all1);
//
//        em.clear();
//
//        log.info("===================================== 2번 ============================================");
//        List<Notice> all2 = noticeJpaRepository.findAllWithRolePermissions();
//        printNotices(all2);
//
//        em.clear();

//        log.info("===================================== 3번 ============================================");
//        List<Notice> all3 = noticeJpaRepository.findAllWithRolePermissionsV2();
//        printNotices(all3);

        log.info("===================================== 4번 ============================================");
        List<Notice> all4 = noticeJpaRepository.findAllWithRolePermissionsV3();
        printNotices(all4);

    }


    private void printNotices(List<Notice> notices) {
        log.info("Notice size: {}", notices.size());
        for (Notice notice : notices) {
            log.info("Notice : {}", notice);
            log.info("  RolePermission : {}", notice.getRolePermissions().size());
            if (!notice.getRolePermissions().isEmpty()) {
                notice.getRolePermissions().forEach(rolePermission ->
                        log.info("  RolePermission : {}", rolePermission));
            } else {
                log.info("  No RolePermissions associated.");
            }
        }
    }
}
