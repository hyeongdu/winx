package com.lge.winx.content.notice.api;

import brave.Request;
import com.lge.winx.content.notice.api.dto.NoticeDetailResponse;
import com.lge.winx.content.notice.api.dto.NoticeSummaryDto;
import com.lge.winx.content.notice.application.port.NoticeDetailUseCase;
import com.lge.winx.content.notice.application.port.NoticePageUseCase;
import com.lge.winx.shared.logging.LogTraceAop;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/notices")
@RequiredArgsConstructor
@LogTraceAop(printParam = true)
@Slf4j
public class NoticeQueryController {

    private final NoticePageUseCase noticePageUseCase;
    private final NoticeDetailUseCase noticeDetailUseCase;

    @GetMapping
    public BaseResDto<Page<NoticeSummaryDto>> getNotices(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "regDtm,desc") String sort,
            @Parameter(description = "사업 ID", required = true) @RequestParam("businessId") Long businessId,
            @RequestParam(defaultValue = "ko") String lang,
            @Parameter(description = "검색어 (제목, 내용, 작성자)") @RequestParam(required = false) String keyword) {

        return BaseResDto.success(noticePageUseCase.getNoticesLegacy(page, size, sort, businessId, lang, keyword));
    }

    @GetMapping("/{noticeId}")
    public BaseResDto<NoticeDetailResponse> getNoticeDetail(@PathVariable Long noticeId) {
        return BaseResDto.success(noticeDetailUseCase.getNoticeDetail(noticeId));
    }

    @GetMapping("/dashboard")
    public BaseResDto<java.util.List<com.lge.winx.content.notice.api.dto.NoticeTopSummaryDto>> getTop3Notices(
            @RequestParam(required = false) Long businessId,
            @RequestParam(defaultValue = "ko") String lang) {

        log.info("getTop3Notices called with businessId: {}", businessId);
        return BaseResDto.success(noticePageUseCase.getTop3Notices(businessId, lang));
    }
}
