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
import org.junit.jupiter.api.DisplayName;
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
    @DisplayName("즐겨찾기 등록 시 접근 가능한 메뉴이고 미등록 상태면 저장한다")
    void addBookmark_savesWhenMenuIsAccessibleAndNotExists() {
        // Given
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("1001", "N/A"));
        when(menuAccessPolicyUseCase.isAccessibleMenu(1001L, 10L, "M001")).thenReturn(true);
        when(bookmarkQueryPort.existsBy(1001L, 10L, "M001")).thenReturn(false);

        // When
        v2BookmarkCommandService.addBookmark(10L, "M001");

        // Then
        verify(bookmarkCommandPort).save(1001L, 10L, "M001");
    }

    @Test
    @DisplayName("즐겨찾기 등록 시 이미 등록된 메뉴면 중복 저장하지 않는다")
    void addBookmark_doesNotSaveWhenAlreadyExists() {
        // Given
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("1001", "N/A"));
        when(menuAccessPolicyUseCase.isAccessibleMenu(1001L, 10L, "M001")).thenReturn(true);
        when(bookmarkQueryPort.existsBy(1001L, 10L, "M001")).thenReturn(true);

        // When
        v2BookmarkCommandService.addBookmark(10L, "M001");

        // Then
        verify(bookmarkCommandPort, never()).save(1001L, 10L, "M001");
    }

    @Test
    @DisplayName("즐겨찾기 등록 시 접근 불가 메뉴면 예외를 던진다")
    void addBookmark_throwsAccessDeniedWhenMenuIsNotAccessible() {
        // Given
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("1001", "N/A"));
        when(menuAccessPolicyUseCase.isAccessibleMenu(1001L, 10L, "M001")).thenReturn(false);

        // When
        CustomApiException e =
                assertThrows(CustomApiException.class, () -> v2BookmarkCommandService.addBookmark(10L, "M001"));

        // Then
        assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.ACCESS_DENIED);
        verify(bookmarkQueryPort, never()).existsBy(1001L, 10L, "M001");
        verify(bookmarkCommandPort, never()).save(1001L, 10L, "M001");
    }

    @Test
    @DisplayName("즐겨찾기 해제 시 조건에 맞는 즐겨찾기를 삭제한다")
    void removeBookmark_deletesBookmarkByCondition() {
        // Given
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("1001", "N/A"));

        // When
        v2BookmarkCommandService.removeBookmark(10L, "M001");

        // Then
        verify(bookmarkCommandPort).deleteBy(1001L, 10L, "M001");
    }
}
