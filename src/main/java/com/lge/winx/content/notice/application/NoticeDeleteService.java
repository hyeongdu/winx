package com.lge.winx.content.notice.application;

import com.lge.winx.content.notice.application.port.NoticeDeleteUseCase;
import com.lge.winx.content.notice.persistence.port.NoticeCommandPort;
import com.lge.winx.content.notice.persistence.port.NoticeQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class NoticeDeleteService implements NoticeDeleteUseCase {

    private final NoticeQueryPort noticeQueryPort;
    private final NoticeCommandPort noticeCommandPort;

    @Override
    public void delete(Long noticeId) {
        noticeQueryPort.findById(noticeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                        "Notice not found: " + noticeId));

        noticeCommandPort.deactivate(noticeId);
    }
}
