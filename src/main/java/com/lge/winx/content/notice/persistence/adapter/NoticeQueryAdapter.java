package com.lge.winx.content.notice.persistence.adapter;

import com.lge.winx.content.notice.application.dto.NoticeSearchCondition;
import com.lge.winx.content.notice.persistence.entity.Notice;
import com.lge.winx.content.notice.persistence.port.NoticeQueryPort;
import com.lge.winx.content.notice.persistence.query.NoticeQuerydslRepository;
import com.lge.winx.content.notice.persistence.repository.NoticeJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NoticeQueryAdapter implements NoticeQueryPort {

    private final NoticeJpaRepository noticeRepository;
    private final NoticeQuerydslRepository noticeQuerydslRepository;

    @Override
    public Page<Notice> findAll(Long businessId, Pageable pageable) {
        return noticeRepository.findAllByNodeBusinessId(businessId, pageable);
    }

    @Override
    public Page<Notice> findAll(NoticeSearchCondition condition, Pageable pageable) {
        return noticeQuerydslRepository.findAll(condition, pageable);
    }

    @Override
    public List<Notice> findTop3ByBusinessId(Long businessId, String userRoleCode, boolean filterByDate) {
        return noticeQuerydslRepository.findTop3ByBusinessId(businessId, userRoleCode, filterByDate);
    }

    @Override
    public Optional<Notice> findById(Long noticeId) {
        return noticeRepository.findById(noticeId);
    }
}
