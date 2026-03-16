package com.lge.winx.content.notice.api;

import com.lge.winx.content.notice.api.dto.CreateNoticeV2Request;
import com.lge.winx.content.notice.api.dto.UpdateNoticeRequest;
import com.lge.winx.content.notice.application.port.NoticeCommandUseCase;
import com.lge.winx.content.notice.application.port.NoticeDeleteUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/notices")
@RequiredArgsConstructor
@Tag(name = "V2 Notice", description = "공지사항 등록/수정")
public class NoticeCommandController {

    private final NoticeCommandUseCase noticeCommandUseCase;
    private final NoticeDeleteUseCase noticeDeleteUseCase;

    @PostMapping
    public BaseResDto<Object> createNotice(@Valid @RequestBody CreateNoticeV2Request request) {

        noticeCommandUseCase.create(request);

        return BaseResDto.success();
    }

    @PutMapping("/{noticeId}")
    public BaseResDto<Object> updateNotice(
            @PathVariable Long noticeId,
            @Valid @RequestBody UpdateNoticeRequest request) {

        noticeCommandUseCase.update(noticeId, request);

        return BaseResDto.success();
    }

    @DeleteMapping("/{noticeId}")
    public BaseResDto<Object> deleteNotice(@PathVariable Long noticeId) {

        noticeDeleteUseCase.delete(noticeId);

        return BaseResDto.success();
    }
}
