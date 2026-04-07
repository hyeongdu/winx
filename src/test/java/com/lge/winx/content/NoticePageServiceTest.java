package com.lge.winx.content;

import com.lge.winx.content.notice.api.dto.NoticeSummaryDto;
import com.lge.winx.content.notice.application.NoticePageService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;

@Slf4j
@SpringBootTest
@ActiveProfiles("local")
class NoticePageServiceTest {

    @Autowired
    private NoticePageService noticePageService;

    @Test
    void getNoticesPage() {
        Page<NoticeSummaryDto> notices = noticePageService.getNoticesLegacy(0, 20, "regDtm,desc", 1L, "en");

        log.info("notices : {}", notices);
    }
}
