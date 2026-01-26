package com.lge.winx.content.notice.application.port;

import com.lge.winx.content.notice.api.dto.CreateNoticeV2Request;
import com.lge.winx.content.notice.api.dto.UpdateNoticeRequest;

public interface NoticeCommandUseCase {
    void create(CreateNoticeV2Request request);
    void update(Long noticeId, UpdateNoticeRequest request);
}
