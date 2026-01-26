package com.lge.winx.old.feature.bookmark;

import com.lge.winx.old.feature.bookmark.dto.BookmarkDto;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/bookmarks")
@RequiredArgsConstructor
public class BookmarkController {
    private final BookmarkService bookmarkService;

    @GetMapping
    public ResponseEntity<List<BookmarkDto>> getBookmarks(HttpServletRequest request) {
        String userId = (String) request.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(401).build(); // 인증 실패
        }
        return ResponseEntity.ok(bookmarkService.getBookmarks(userId));
    }

    @PostMapping
    public ResponseEntity<?> updateBookmarks(HttpServletRequest request, @RequestBody List<BookmarkDto> bookmarks) {
        String userId = (String) request.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(401).build(); // 인증 실패
        }
        bookmarkService.updateBookmarks(userId, bookmarks);
        return ResponseEntity.ok().build();
    }
}
