package com.lge.winx.account.bookmark.persistence.port;

import com.lge.winx.account.bookmark.domain.Bookmark;

public interface BookmarkCommandPort {

    void save(Bookmark bookmark);

    void deleteById(Long id);

}
