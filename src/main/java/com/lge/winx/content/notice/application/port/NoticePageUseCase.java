package com.lge.winx.content.notice.application.port;

import com.lge.winx.content.notice.api.dto.NoticeSummaryDto;
import org.springframework.data.domain.Page;

public interface NoticePageUseCase {
    Page<NoticeSummaryDto> getNoticesLegacy(int page, int size, String sort, Long businessId);

    Page<NoticeSummaryDto> getNoticesQuerydsl(int page, int size, String sort, String title, Boolean isActive);

    java.util.List<com.lge.winx.content.notice.api.dto.NoticeTopSummaryDto> getTop3Notices(Long businessId);
}
