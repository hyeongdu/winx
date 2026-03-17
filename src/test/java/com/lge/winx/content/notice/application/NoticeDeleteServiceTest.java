package com.lge.winx.content.notice.application;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.content.notice.persistence.entity.Notice;
import com.lge.winx.content.notice.persistence.port.NoticeCommandPort;
import com.lge.winx.content.notice.persistence.port.NoticeQueryPort;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("NoticeDeleteService 테스트")
class NoticeDeleteServiceTest {

    @Mock
    private NoticeQueryPort noticeQueryPort;

    @Mock
    private NoticeCommandPort noticeCommandPort;

    @InjectMocks
    private NoticeDeleteService noticeDeleteService;

    @Test
    @DisplayName("존재하는 공지 삭제 → deactivate(deleteById) 호출")
    void delete_success() {
        Notice notice = new Notice();
        notice.setId(1L);
        when(noticeQueryPort.findById(1L)).thenReturn(Optional.of(notice));

        noticeDeleteService.delete(1L);

        verify(noticeCommandPort).deactivate(1L);
    }

    @Test
    @DisplayName("존재하지 않는 공지 삭제 → CustomApiException 발생, deactivate 미호출")
    void delete_fail_whenNoticeNotFound() {
        when(noticeQueryPort.findById(999L)).thenReturn(Optional.empty());

        assertThrows(CustomApiException.class, () -> noticeDeleteService.delete(999L));

        verify(noticeCommandPort, never()).deactivate(999L);
    }
}
