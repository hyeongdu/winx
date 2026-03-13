package com.lge.winx.account.bookmark.api;

import com.lge.winx.account.bookmark.api.dto.V2BookmarkCommandRequest;
import com.lge.winx.account.bookmark.api.dto.V2BookmarkMenuResponse;
import com.lge.winx.account.bookmark.application.dto.BookmarkMenuItemDto;
import com.lge.winx.account.bookmark.application.port.V2BookmarkCommandUseCase;
import com.lge.winx.account.bookmark.application.port.V2BookmarkQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Bookmark", description = "즐겨찾기 V2 API")
@RestController
@RequestMapping("/v2/account/bookmarks")
@RequiredArgsConstructor
public class V2BookmarkController {

    private final V2BookmarkQueryUseCase v2BookmarkQueryUseCase;
    private final V2BookmarkCommandUseCase v2BookmarkCommandUseCase;

    @Operation(summary = "즐겨찾기 조회", description = "현재 로그인 사용자의 사업 기준 즐겨찾기 목록을 조회합니다.")
    @GetMapping
    public BaseResDto<List<V2BookmarkMenuResponse>> getBookmarks(
            @Parameter(description = "사업 ID", example = "1") @RequestParam Long businessId) {
        List<BookmarkMenuItemDto> bookmarks = v2BookmarkQueryUseCase.getBookmarks(businessId);
        return BaseResDto.success(
                bookmarks.stream()
                        .map(V2BookmarkMenuResponse::from)
                        .toList()
        );
    }

    @Operation(summary = "즐겨찾기 등록", description = "현재 로그인 사용자의 즐겨찾기를 등록합니다. 이미 등록된 경우 그대로 성공 처리됩니다.")
    @PostMapping
    public BaseResDto<Void> addBookmark(@Valid @RequestBody V2BookmarkCommandRequest request) {
        v2BookmarkCommandUseCase.addBookmark(request.getBusinessId(), request.getMenuCode());
        return BaseResDto.success();
    }

    @Operation(summary = "즐겨찾기 해제", description = "현재 로그인 사용자의 즐겨찾기를 해제합니다. 없으면 그대로 성공 처리됩니다.")
    @DeleteMapping("/{menuCode}")
    public BaseResDto<Void> removeBookmark(
            @Parameter(description = "메뉴 코드", example = "05") @PathVariable String menuCode,
            @Parameter(description = "사업 ID", example = "1") @RequestParam Long businessId) {
        v2BookmarkCommandUseCase.removeBookmark(businessId, menuCode);
        return BaseResDto.success();
    }
}
