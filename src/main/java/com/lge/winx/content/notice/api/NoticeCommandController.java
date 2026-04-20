package com.lge.winx.content.notice.api;

import com.lge.winx.content.notice.api.dto.CreateNoticeV2Request;
import com.lge.winx.content.notice.api.dto.UpdateNoticeRequest;
import com.lge.winx.content.notice.application.port.NoticeCommandUseCase;
import com.lge.winx.content.notice.application.port.NoticeDeleteUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/v2/notices")
@RequiredArgsConstructor
@Tag(name = "V2 Notice", description = "공지사항 등록/수정")
public class NoticeCommandController {

    private final NoticeCommandUseCase noticeCommandUseCase;
    private final NoticeDeleteUseCase noticeDeleteUseCase;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequestBody(content = @Content(encoding = @Encoding(name = "request", contentType = MediaType.APPLICATION_JSON_VALUE)))
    public BaseResDto<Object> createNotice(
            @Valid @RequestPart("request") CreateNoticeV2Request request,
            @RequestPart(value = "files", required = false) List<MultipartFile> files) {

        noticeCommandUseCase.create(request, files);

        return BaseResDto.success();
    }

    @PutMapping(value = "/{noticeId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequestBody(content = @Content(encoding = @Encoding(name = "request", contentType = MediaType.APPLICATION_JSON_VALUE)))
    public BaseResDto<Object> updateNotice(
            @PathVariable Long noticeId,
            @Valid @RequestPart("request") UpdateNoticeRequest request,
            @RequestPart(value = "files", required = false) List<MultipartFile> files) {

        noticeCommandUseCase.update(noticeId, request, files);

        return BaseResDto.success();
    }

    @DeleteMapping("/{noticeId}")
    public BaseResDto<Object> deleteNotice(@PathVariable Long noticeId) {

        noticeDeleteUseCase.delete(noticeId);

        return BaseResDto.success();
    }
}
