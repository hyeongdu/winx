package com.lge.winx.account.bookmark.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.bookmark.application.dto.BookmarkMenuItemDto;
import com.lge.winx.account.bookmark.persistence.port.V2BookmarkQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class V2BookmarkQueryServiceTest {

    @Mock
    private UserBusinessRoleResolver userBusinessRoleResolver;

    @Mock
    private V2BookmarkQueryPort bookmarkQueryPort;

    @InjectMocks
    private V2BookmarkQueryService v2BookmarkQueryService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getBookmarks_returnsList_whenUserAndRoleAreValid() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("1001", "N/A"));
        when(userBusinessRoleResolver.getRoleCodeOrThrow(1001L, 10L)).thenReturn("05");
        when(bookmarkQueryPort.findBookmarkMenus(1001L, 10L, "05"))
                .thenReturn(List.of(new BookmarkMenuItemDto("M001", "Dashboard")));

        List<BookmarkMenuItemDto> result = v2BookmarkQueryService.getBookmarks(10L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getMenuCode()).isEqualTo("M001");
        verify(userBusinessRoleResolver).getRoleCodeOrThrow(1001L, 10L);
        verify(bookmarkQueryPort).findBookmarkMenus(1001L, 10L, "05");
    }

    @Test
    void getBookmarks_throwsUnauthorized_whenContextUserIsBlank() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("", "N/A"));

        CustomApiException e = assertThrows(CustomApiException.class, () -> v2BookmarkQueryService.getBookmarks(10L));

        assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.UNAUTHORIZED);
    }
}
