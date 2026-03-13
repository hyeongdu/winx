package com.lge.winx.account.bookmark.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.port.MenuAccessPolicyUseCase;
import com.lge.winx.account.bookmark.persistence.port.V2BookmarkCommandPort;
import com.lge.winx.account.bookmark.persistence.port.V2BookmarkQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class V2BookmarkCommandServiceTest {

    @Mock
    private MenuAccessPolicyUseCase menuAccessPolicyUseCase;

    @Mock
    private V2BookmarkQueryPort bookmarkQueryPort;

    @Mock
    private V2BookmarkCommandPort bookmarkCommandPort;

    @InjectMocks
    private V2BookmarkCommandService v2BookmarkCommandService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void addBookmark_saves_whenAccessibleAndNotExists() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("1001", "N/A"));
        when(menuAccessPolicyUseCase.isAccessibleMenu(1001L, 10L, "M001")).thenReturn(true);
        when(bookmarkQueryPort.existsBy(1001L, 10L, "M001")).thenReturn(false);

        v2BookmarkCommandService.addBookmark(10L, "M001");

        verify(bookmarkCommandPort).save(1001L, 10L, "M001");
    }

    @Test
    void addBookmark_doesNotSave_whenAlreadyExists() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("1001", "N/A"));
        when(menuAccessPolicyUseCase.isAccessibleMenu(1001L, 10L, "M001")).thenReturn(true);
        when(bookmarkQueryPort.existsBy(1001L, 10L, "M001")).thenReturn(true);

        v2BookmarkCommandService.addBookmark(10L, "M001");

        verify(bookmarkCommandPort, never()).save(1001L, 10L, "M001");
    }

    @Test
    void addBookmark_throwsAccessDenied_whenMenuNotAccessible() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("1001", "N/A"));
        when(menuAccessPolicyUseCase.isAccessibleMenu(1001L, 10L, "M001")).thenReturn(false);

        CustomApiException e =
                assertThrows(CustomApiException.class, () -> v2BookmarkCommandService.addBookmark(10L, "M001"));

        assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.ACCESS_DENIED);
        verify(bookmarkQueryPort, never()).existsBy(1001L, 10L, "M001");
        verify(bookmarkCommandPort, never()).save(1001L, 10L, "M001");
    }

    @Test
    void addBookmark_throwsUnauthorized_whenContextUserIsBlank() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("", "N/A"));

        CustomApiException e =
                assertThrows(CustomApiException.class, () -> v2BookmarkCommandService.addBookmark(10L, "M001"));

        assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.UNAUTHORIZED);
    }

    @Test
    void removeBookmark_deletesByCondition() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("1001", "N/A"));

        v2BookmarkCommandService.removeBookmark(10L, "M001");

        verify(bookmarkCommandPort).deleteBy(1001L, 10L, "M001");
    }
}
