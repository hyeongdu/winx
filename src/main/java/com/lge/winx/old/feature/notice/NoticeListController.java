package com.lge.winx.old.feature.notice;

import com.lge.winx.old.feature.notice.dto.NoticeDto;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/notices")
@RequiredArgsConstructor
public class NoticeListController {

    private final NoticeListService noticeListService;

    /**
     * 모든 공지사항 목록 조회 (관리자용) - 페이징 지원
     */
    @GetMapping
    public ResponseEntity<Page<NoticeDto>> getAllNotices(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("registeredDate").descending());
        Page<NoticeDto> notices = noticeListService.getAllNotices(pageable);
        return ResponseEntity.ok(notices);
    }

    /**
     * 노출된 공지사항 목록 조회 (일반 사용자용) - 페이징 지원
     */
    @GetMapping("/visible")
    public ResponseEntity<Page<NoticeDto>> getVisibleNotices(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("registeredDate").descending());
        Page<NoticeDto> notices = noticeListService.getVisibleNotices(pageable);
        return ResponseEntity.ok(notices);
    }

    /**
     * 공지기간 내에 있고 노출 가능한 공지사항 조회 (Home 페이지용) - 페이징 지원
     * 사용자 권한에 따라 필터링 (viewTo가 NULL이면 전체 대상, 특정 권한이면 해당 권한 사용자만)
     */
    @GetMapping("/active")
    public ResponseEntity<Page<NoticeDto>> getActiveVisibleNotices(
            HttpServletRequest request,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Pageable pageable = PageRequest.of(page, size, Sort.by("registeredDate").descending());

            // 사용자 권한 코드 가져오기 (선택적)
            String permissionCodeStr = (String) request.getAttribute("permissionCode");
            Integer userPermissionCode = null;
            if (permissionCodeStr != null && !permissionCodeStr.isEmpty()) {
                try {
                    // permissionCode가 숫자 문자열인 경우
                    userPermissionCode = Integer.parseInt(permissionCodeStr);
                } catch (NumberFormatException e) {
                    // permissionCode가 문자열인 경우 (예: "ADMIN", "PMO") - common_user_permissions에서 조회 필요
                    // 일단 NULL로 처리 (필요시 추가 구현)
                }
            }

            Page<NoticeDto> notices;
            if (userPermissionCode != null) {
                notices = noticeListService.getActiveVisibleNotices(pageable, userPermissionCode);
            } else {
                notices = noticeListService.getActiveVisibleNotices(pageable);
            }

            return ResponseEntity.ok(notices);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }
}
