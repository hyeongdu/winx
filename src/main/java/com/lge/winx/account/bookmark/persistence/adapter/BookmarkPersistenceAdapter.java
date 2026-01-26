package com.lge.winx.account.bookmark.persistence.adapter;


import com.lge.winx.account.bookmark.domain.Bookmark;
import com.lge.winx.account.bookmark.persistence.entity.BookmarkEntity;
import com.lge.winx.account.bookmark.persistence.port.BookmarkQueryPort;
import com.lge.winx.account.bookmark.persistence.port.BookmarkCommandPort;
import com.lge.winx.account.bookmark.persistence.repository.BookmarkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class BookmarkPersistenceAdapter implements BookmarkQueryPort, BookmarkCommandPort {

    private final BookmarkRepository bookmarkRepository;

    @Override
    public void save(Bookmark bookmark) {
        bookmarkRepository.save(toEntity(bookmark));
    }

    @Override
    public void deleteById(Long id) {
        bookmarkRepository.deleteById(id);
    }

    @Override
    public java.util.Optional<Long> findIdBy(Bookmark bookmark) {
        return bookmarkRepository.findIdByUserIdAndMenuCode(bookmark.getUserId(), bookmark.getMenuCode());
    }

    private BookmarkEntity toEntity(Bookmark bookmark) {
        return new BookmarkEntity(bookmark.getUserId(), bookmark.getMenuCode());
    }

}
