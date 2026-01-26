package com.lge.winx.content.notice.persistence.adapter;

import com.lge.winx.content.notice.persistence.repository.NoticeRolePermissionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;


@SpringBootTest
class NoticeRolePermissionCommandAdapterTest {



    @Autowired
    private NoticeRolePermissionRepository noticeRolePermissionRepository;


    @Test
    @Transactional
    void test() {
        noticeRolePermissionRepository.deleteAllByNoticeId(1L);
    }

}