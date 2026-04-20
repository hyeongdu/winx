package com.lge.winx.content.notice.application.port;

import com.lge.winx.content.notice.api.dto.CreateNoticeV2Request;
import com.lge.winx.content.notice.api.dto.UpdateNoticeRequest;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface NoticeCommandUseCase {
    void create(CreateNoticeV2Request request, List<MultipartFile> files);
    void update(Long noticeId, UpdateNoticeRequest request, List<MultipartFile> files);
}
