package com.lge.winx.account.bookmark.application;

import com.lge.winx.account.bookmark.api.dto.RegisterBookmarkRequest;
import com.lge.winx.account.bookmark.application.port.RegisterBookMarkUseCase;
import com.lge.winx.account.bookmark.domain.Bookmark;
import com.lge.winx.account.bookmark.persistence.port.BookmarkCommandPort;
import com.lge.winx.account.bookmark.persistence.port.BookmarkQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class RegisterBookMarkService implements RegisterBookMarkUseCase {

    private final BookmarkCommandPort bookmarkCommandPort;
    private final BookmarkQueryPort bookmarkQueryPort;

    @Override
    @Transactional
    public void register(String memberNo, RegisterBookmarkRequest request) {

        Bookmark bookmark = new Bookmark(memberNo, request.getMenuCode());

        bookmarkQueryPort.findIdBy(bookmark)
                .ifPresentOrElse(
                        bookmarkCommandPort::deleteById,
                        () -> bookmarkCommandPort.save(bookmark)
                );
    }

}



