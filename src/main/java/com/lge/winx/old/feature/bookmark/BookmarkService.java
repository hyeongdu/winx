package com.lge.winx.old.feature.bookmark;

import com.lge.winx.old.domain.user.Bookmark;
import com.lge.winx.old.domain.user.User;
import com.lge.winx.old.feature.bookmark.dto.BookmarkDto;
import com.lge.winx.old.feature.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class BookmarkService {
    private final OldBookmarkRepository oldBookmarkRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<BookmarkDto> getBookmarks(String userId) {
        List<Bookmark> bookmarks = oldBookmarkRepository.findByUserId(userId);
        return bookmarks.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public void updateBookmarks(String userId, List<BookmarkDto> bookmarkDtos) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        // 기존 북마크 삭제
        oldBookmarkRepository.deleteByUserId(userId);

        // 새 북마크 저장
        List<Bookmark> newBookmarks = bookmarkDtos.stream()
                .map(dto -> convertToEntity(dto, user))
                .collect(Collectors.toList());

        oldBookmarkRepository.saveAll(newBookmarks);
    }

    private BookmarkDto convertToDto(Bookmark bookmark) {
        BookmarkDto dto = new BookmarkDto();
        dto.setId(bookmark.getBookmarkId());
        dto.setName(bookmark.getName());
        dto.setTab(bookmark.getTab());
        dto.setPath(bookmark.getPath());
        return dto;
    }

    private Bookmark convertToEntity(BookmarkDto dto, User user) {
        Bookmark bookmark = new Bookmark();
        bookmark.setUser(user);
        bookmark.setBookmarkId(dto.getId());
        bookmark.setName(dto.getName());
        bookmark.setTab(dto.getTab());
        bookmark.setPath(dto.getPath());
        return bookmark;
    }
}
