package com.lge.winx.content.notice.persistence.port;

import com.lge.winx.content.notice.application.dto.NoticeSearchCondition;
import com.lge.winx.content.notice.persistence.entity.Notice;
import java.util.Optional;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NoticeQueryPort {
    Page<Notice> findAll(Long businessId, Pageable pageable);

    Page<Notice> findAll(NoticeSearchCondition condition, Pageable pageable);

    List<Notice> findTop3ByBusinessId(Long businessId, String userRoleCode, boolean filterByDate);

    Optional<Notice> findById(Long noticeId);
}
