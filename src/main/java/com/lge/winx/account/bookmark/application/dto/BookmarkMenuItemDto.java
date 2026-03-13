package com.lge.winx.account.bookmark.application.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BookmarkMenuItemDto {

    private String menuCode;
    private String menuName;

    public BookmarkMenuItemDto(String menuCode, String menuName) {
        this.menuCode = menuCode;
        this.menuName = menuName;
    }
}
