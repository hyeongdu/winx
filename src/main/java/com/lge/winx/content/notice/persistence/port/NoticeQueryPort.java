package com.lge.winx.content.notice.persistence.port;

import com.lge.winx.content.notice.application.dto.NoticeSearchCondition;
import com.lge.winx.content.notice.persistence.entity.Notice;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NoticeQueryPort {
    Page<Notice> findAll(Pageable pageable);
    Page<Notice> findAll(NoticeSearchCondition condition, Pageable pageable);
    Optional<Notice> findById(Long noticeId);
}
