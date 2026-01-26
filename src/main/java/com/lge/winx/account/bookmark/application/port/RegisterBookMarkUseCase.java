package com.lge.winx.account.bookmark.application.port;

import com.lge.winx.account.bookmark.api.dto.RegisterBookmarkRequest;


/*
* - 등록된 북마크인지 확인한다.
* - 등록된 북마크인 경우
*       삭제한다.
*   등록된 북마크가 아닌 경우
*       유효한 메뉴 코드인지 확인한다.
*       등록한다.
*
* */
public interface RegisterBookMarkUseCase {
    void register(String memberNo, RegisterBookmarkRequest request);
}
