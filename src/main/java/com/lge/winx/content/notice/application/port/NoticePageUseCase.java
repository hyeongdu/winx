package com.lge.winx.content.notice.application.port;

import com.lge.winx.content.notice.api.dto.NoticeSummaryDto;
import com.lge.winx.content.notice.api.dto.NoticeTopSummaryDto;
import org.springframework.data.domain.Page;

import java.util.List;

public interface NoticePageUseCase {
    Page<NoticeSummaryDto> getNoticesLegacy(int page, int size, String sort, Long businessId);

    Page<NoticeSummaryDto> getNoticesQuerydsl(int page, int size, String sort, String title, Boolean isActive);

    List<NoticeTopSummaryDto> getTop3Notices(Long businessId);
}
