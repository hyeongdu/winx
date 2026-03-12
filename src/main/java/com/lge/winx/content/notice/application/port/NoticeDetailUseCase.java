package com.lge.winx.content.notice.application.port;

import com.lge.winx.content.notice.api.dto.NoticeDetailResponse;

public interface NoticeDetailUseCase {
    NoticeDetailResponse getNoticeDetail(Long noticeId);
}
