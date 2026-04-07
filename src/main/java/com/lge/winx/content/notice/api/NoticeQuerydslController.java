package com.lge.winx.content.notice.api;

import com.lge.winx.content.notice.api.dto.NoticeSummaryDto;
import com.lge.winx.content.notice.application.port.NoticePageUseCase;
import com.lge.winx.shared.res.BaseResDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/notices/querydsl")
@RequiredArgsConstructor
public class NoticeQuerydslController {

    private final NoticePageUseCase noticePageUseCase;

    @GetMapping
    public BaseResDto<Page<NoticeSummaryDto>> getNoticesQuerydsl(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "regDtm,desc") String sort,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Boolean isActive,
            @RequestParam(defaultValue = "en") String lang) {
        return BaseResDto.success(
                noticePageUseCase.getNoticesQuerydsl(page, size, sort, title, isActive, lang)
        );
    }
}
