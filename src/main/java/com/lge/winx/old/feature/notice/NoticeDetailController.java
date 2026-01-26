package com.lge.winx.old.feature.notice;

import com.lge.winx.old.feature.notice.dto.NoticeDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/notices")
@RequiredArgsConstructor
public class NoticeDetailController {

    private final NoticeDetailService noticeDetailService;

    /**
     * 공지사항 상세 조회
     */
    @GetMapping("/{id}")
    public ResponseEntity<NoticeDto> getNotice(@PathVariable Long id) {
        try {
            NoticeDto notice = noticeDetailService.getNotice(id);
            return ResponseEntity.ok(notice);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }
}
