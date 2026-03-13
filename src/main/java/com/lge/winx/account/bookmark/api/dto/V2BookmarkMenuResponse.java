package com.lge.winx.account.bookmark.api.dto;

import com.lge.winx.account.bookmark.application.dto.BookmarkMenuItemDto;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "즐겨찾기 메뉴 응답")
public class V2BookmarkMenuResponse {

    @Schema(description = "메뉴 코드", example = "M001")
    private String menuCode;

    @Schema(description = "메뉴명", example = "Dashboard")
    private String menuName;

    public V2BookmarkMenuResponse(String menuCode, String menuName) {
        this.menuCode = menuCode;
        this.menuName = menuName;
    }

    public static V2BookmarkMenuResponse from(BookmarkMenuItemDto dto) {
        return new V2BookmarkMenuResponse(dto.getMenuCode(), dto.getMenuName());
    }
}
