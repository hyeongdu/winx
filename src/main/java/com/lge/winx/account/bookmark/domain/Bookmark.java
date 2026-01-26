package com.lge.winx.account.bookmark.domain;


import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
public class Bookmark {

    private final long id;
    private final String userId;
    private final String menuCode;

    public Bookmark(String userId, long id, String menuCode) {
        this.id = id;
        this.userId = userId;
        this.menuCode = menuCode;
    }

    public Bookmark(String userId, String menuCode) {
        this.id = 0;
        this.userId = userId;
        this.menuCode = menuCode;
    }


}
