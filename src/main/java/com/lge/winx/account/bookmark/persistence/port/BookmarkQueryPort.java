package com.lge.winx.account.bookmark.persistence.port;

import com.lge.winx.account.bookmark.domain.Bookmark;
import java.util.Optional;

public interface BookmarkQueryPort {

    Optional<Long> findIdBy(Bookmark bookmark);

}
