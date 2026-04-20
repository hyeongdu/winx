package com.lge.winx.content.notice.application;

import com.lge.winx.attachment.application.port.AttachmentCommandUseCase;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.content.notice.api.dto.CreateNoticeV2Request;
import com.lge.winx.content.notice.api.dto.UpdateNoticeRequest;
import com.lge.winx.content.notice.persistence.entity.Notice;
import com.lge.winx.content.notice.persistence.port.NoticeCommandPort;
import com.lge.winx.content.notice.persistence.port.NoticeQueryPort;
import com.lge.winx.content.notice.persistence.port.NoticeRolePermissionCommandPort;
import com.lge.winx.shared.exception.CustomApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoticeCommandServiceTest {

    @Mock
    private NoticeQueryPort noticeQueryPort;

    @Mock
    private NoticeCommandPort noticeCommandPort;

    @Mock
    private NoticeRolePermissionCommandPort noticeRolePermissionCommandPort;

    @Mock
    private AttachmentCommandUseCase attachmentCommandUseCase;

    @InjectMocks
    private NoticeCommandService noticeCommandService;

    // ======================== create ========================

    @Test
    void create_success_whenAllRole() {
        // roleCodes에 "999" 포함 → isAllRole=true → 역할 권한 저장 없이 공지만 저장
        CreateNoticeV2Request request = createNoticeRequest(List.of("999"));
        when(noticeCommandPort.save(any())).thenReturn(1L);

        noticeCommandService.create(request, null);

        verify(noticeCommandPort).save(any());
        verify(noticeRolePermissionCommandPort, never()).saveAll(any());
        verify(attachmentCommandUseCase, never()).saveUpload(any(), any());
    }

    @Test
    void create_success_whenSpecificRoles() {
        // 유효한 Role 코드 → isAllRole=false → 역할 권한도 함께 저장
        CreateNoticeV2Request request = createNoticeRequest(List.of("01", "02"));
        when(noticeCommandPort.save(any())).thenReturn(1L);

        noticeCommandService.create(request, null);

        verify(noticeCommandPort).save(any());
        verify(noticeRolePermissionCommandPort).saveAll(any());
        verify(attachmentCommandUseCase, never()).saveUpload(any(), any());
    }

    @Test
    void create_success_whenRoleCodesIsNull() {
        // roleCodes=null 이면 역할 권한 저장 안 함
        CreateNoticeV2Request request = createNoticeRequest(null);
        when(noticeCommandPort.save(any())).thenReturn(1L);

        noticeCommandService.create(request, null);

        verify(noticeCommandPort).save(any());
        verify(noticeRolePermissionCommandPort, never()).saveAll(any());
        verify(attachmentCommandUseCase, never()).saveUpload(any(), any());
    }

    @Test
    void create_success_withFiles() {
        // 파일 포함 → saveUpload 호출
        CreateNoticeV2Request request = createNoticeRequest(List.of("01"));
        List<MultipartFile> files = List.of(mockFile("file1.pdf"), mockFile("file2.pdf"));
        when(noticeCommandPort.save(any())).thenReturn(1L);

        noticeCommandService.create(request, files);

        verify(noticeCommandPort).save(any());
        verify(attachmentCommandUseCase, org.mockito.Mockito.times(2)).saveUpload(any(), any());
    }

    @Test
    void create_fail_whenInvalidRoleCode() {
        // Role enum에 없는 코드 → CustomApiException 발생
        CreateNoticeV2Request request = createNoticeRequest(List.of("01", "INVALID"));

        assertThrows(CustomApiException.class, () -> noticeCommandService.create(request, null));

        verify(noticeCommandPort, never()).save(any());
    }

    // ======================== update ========================

    @Test
    void update_success() {
        Notice notice = createNotice(10L);
        UpdateNoticeRequest request = createUpdateRequest(List.of("01"));
        when(noticeQueryPort.findById(10L)).thenReturn(Optional.of(notice));
        when(noticeCommandPort.save(any())).thenReturn(10L);

        noticeCommandService.update(10L, request, null);

        verify(noticeCommandPort).save(any());
        verify(noticeRolePermissionCommandPort).deleteByNoticeId(10L);
        verify(noticeRolePermissionCommandPort).saveAll(any());
        verify(attachmentCommandUseCase).removeActive(eq(AttachmentTypeCode.NOTICE.getCode()), eq(10L), any());
        verify(attachmentCommandUseCase, never()).saveUpload(any(), any());
    }

    @Test
    void update_success_whenAllRole() {
        // roleCodes에 "999" 포함 → isAllRole=true → 기존 권한 삭제 후 새 권한 저장 안 함
        Notice notice = createNotice(10L);
        UpdateNoticeRequest request = createUpdateRequest(List.of("999"));
        when(noticeQueryPort.findById(10L)).thenReturn(Optional.of(notice));
        when(noticeCommandPort.save(any())).thenReturn(10L);

        noticeCommandService.update(10L, request, null);

        verify(noticeRolePermissionCommandPort).deleteByNoticeId(10L);
        verify(noticeRolePermissionCommandPort, never()).saveAll(any());
        verify(attachmentCommandUseCase).removeActive(eq(AttachmentTypeCode.NOTICE.getCode()), eq(10L), any());
    }

    @Test
    void update_success_withFiles() {
        // 파일 포함 → 기존 첨부 제거 후 새 파일 saveUpload
        Notice notice = createNotice(10L);
        UpdateNoticeRequest request = createUpdateRequest(List.of("01"));
        List<MultipartFile> files = List.of(mockFile("updated.pdf"));
        when(noticeQueryPort.findById(10L)).thenReturn(Optional.of(notice));
        when(noticeCommandPort.save(any())).thenReturn(10L);

        noticeCommandService.update(10L, request, files);

        verify(attachmentCommandUseCase).removeActive(eq(AttachmentTypeCode.NOTICE.getCode()), eq(10L), any());
        verify(attachmentCommandUseCase).saveUpload(any(), any());
    }

    @Test
    void update_fail_whenNoticeNotFound() {
        UpdateNoticeRequest request = createUpdateRequest(List.of("01"));
        when(noticeQueryPort.findById(99L)).thenReturn(Optional.empty());

        assertThrows(CustomApiException.class, () -> noticeCommandService.update(99L, request, null));

        verify(noticeCommandPort, never()).save(any());
    }

    @Test
    void update_fail_whenInvalidRoleCode() {
        // Role enum에 없는 코드 → CustomApiException 발생
        UpdateNoticeRequest request = createUpdateRequest(List.of("01", "INVALID"));

        assertThrows(CustomApiException.class, () -> noticeCommandService.update(10L, request, null));

        verify(noticeCommandPort, never()).save(any());
    }

    // ======================== helpers ========================

    private CreateNoticeV2Request createNoticeRequest(List<String> roleCodes) {
        CreateNoticeV2Request request = new CreateNoticeV2Request();
        ReflectionTestUtils.setField(request, "title", "테스트 공지");
        ReflectionTestUtils.setField(request, "content", "테스트 내용");
        ReflectionTestUtils.setField(request, "startDate", LocalDate.now());
        ReflectionTestUtils.setField(request, "endDate", LocalDate.now().plusDays(7));
        ReflectionTestUtils.setField(request, "status", true);
        ReflectionTestUtils.setField(request, "businessId", 1L);
        ReflectionTestUtils.setField(request, "roleCodes", roleCodes);
        return request;
    }

    private UpdateNoticeRequest createUpdateRequest(List<String> roleCodes) {
        UpdateNoticeRequest request = new UpdateNoticeRequest();
        request.setTitle("수정 공지");
        request.setContent("수정 내용");
        request.setStartDate(LocalDate.now());
        request.setEndDate(LocalDate.now().plusDays(7));
        request.setStatus(true);
        request.setBusinessId(1L);
        request.setRoleCodes(roleCodes);
        return request;
    }

    private MultipartFile mockFile(String filename) {
        return new MockMultipartFile("files", filename, "application/pdf", new byte[]{1, 2, 3});
    }

    private Notice createNotice(Long id) {
        Notice notice = new Notice();
        notice.setId(id);
        notice.setNodeBusinessId(1L);
        notice.setTitle("기존 공지");
        notice.setContent("기존 내용");
        notice.setStartDate(LocalDate.now());
        notice.setEndDate(LocalDate.now().plusDays(7));
        notice.setIsActive(true);
        return notice;
    }
}
