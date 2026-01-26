package com.lge.winx.old.feature.notice;

import com.lge.winx.old.feature.notice.dto.CreateNoticeRequest;
import com.lge.winx.old.feature.notice.dto.NoticeDto;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/notices")
@RequiredArgsConstructor
public class NoticeFormController {

    private final NoticeFormService noticeFormService;

    /**
     * 공지사항 등록
     */
    @PostMapping
    public ResponseEntity<NoticeDto> createNotice(
            @RequestBody CreateNoticeRequest request,
            HttpServletRequest httpRequest) {
        try {
            String authorId = (String) httpRequest.getAttribute("userId");
            if (authorId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            NoticeDto notice = noticeFormService.createNotice(request, authorId);
            return ResponseEntity.status(HttpStatus.CREATED).body(notice);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 공지사항 수정
     */
    @PutMapping("/{id}")
    public ResponseEntity<NoticeDto> updateNotice(
            @PathVariable Long id,
            @RequestBody CreateNoticeRequest request) {
        try {
            NoticeDto notice = noticeFormService.updateNotice(id, request);
            return ResponseEntity.ok(notice);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 공지사항 삭제
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNotice(@PathVariable Long id) {
        try {
            noticeFormService.deleteNotice(id);
            return ResponseEntity.ok().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }
}
