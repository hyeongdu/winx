package com.lge.winx.biz.biznodes.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.port.AuthorityCommandUseCase;
import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import com.lge.winx.attachment.application.dto.AttachmentSaveCommand;
import com.lge.winx.attachment.application.port.AttachmentCommandUseCase;
import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.biz.biznodes.api.dto.BusinessUpdateResponse;
import com.lge.winx.biz.biznodes.application.dto.BusinessUpdateCommand;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.port.BusinessUpdatePort;
import com.lge.winx.biz.biznodes.support.BusinessImageUrls;
import com.lge.winx.biz.syslog.application.enums.businesscard.SysLogBusinessCardDetailCode;
import com.lge.winx.biz.syslog.application.port.BusinessCardUpdateSystemLogUseCase;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BusinessUpdateServiceTest {

    private static final Long USER_ID = 100L;
    private static final Long BUSINESS_ID = 10L;

    @Mock
    private BusinessUpdatePort businessUpdatePort;
    @Mock
    private AuthorityCommandUseCase authorityCommandUseCase;
    @Mock
    private AttachmentCommandUseCase attachmentCommandUseCase;
    @Mock
    private AttachmentQueryUseCase attachmentQueryUseCase;
    @Mock
    private BusinessCardUpdateSystemLogUseCase businessCardUpdateSystemLogUseCase;

    @InjectMocks
    private BusinessUpdateService businessUpdateService;

    private NodeBusiness business;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(USER_ID), "N/A", Collections.emptyList()));

        business = new NodeBusiness();
        ReflectionTestUtils.setField(business, "id", BUSINESS_ID);
        business.setCode("B0001");
        business.setName("Old Business");
        business.setIsHidden(false);
        business.setIsActive(true);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("사업카드 수정 시 새 이미지가 있으면 이미지 교체와 변경 항목 로그를 처리한다")
    void update_withNewImage_replacesActiveUploadAndReturnsImageUrl() {
        // Given
        MockMultipartFile image = new MockMultipartFile(
                "image", "card.png", "image/png", new byte[]{1, 2, 3});
        when(businessUpdatePort.findActiveBusinessById(BUSINESS_ID)).thenReturn(Optional.of(business));
        when(businessUpdatePort.existsActiveBusinessByNameAndIdNot("New Business", BUSINESS_ID)).thenReturn(false);
        when(attachmentQueryUseCase.findActive(AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(), BUSINESS_ID))
                .thenReturn(Optional.of(new AttachmentMetadataDto(
                        1L,
                        AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(),
                        BUSINESS_ID,
                        "card.png",
                        "01/card.png")));

        // When
        BusinessUpdateResponse response = businessUpdateService.update(
                new BusinessUpdateCommand(BUSINESS_ID, "  New Business  ", true, false),
                image);

        // Then
        assertEquals(BUSINESS_ID, response.getBusinessId());
        assertEquals("New Business", response.getBusinessName());
        assertEquals(Boolean.TRUE, response.getIsHidden());
        assertEquals(BusinessImageUrls.of(BUSINESS_ID), response.getImageUrl());
        assertEquals(business.getUpdDtm(), response.getUpdatedAt());

        ArgumentCaptor<AttachmentSaveCommand> commandCaptor = ArgumentCaptor.forClass(AttachmentSaveCommand.class);
        verify(attachmentCommandUseCase).replaceActiveUpload(commandCaptor.capture(), eq(image));
        assertEquals(AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(), commandCaptor.getValue().attachTypeCode());
        assertEquals(BUSINESS_ID, commandCaptor.getValue().refId());
        assertEquals(String.valueOf(USER_ID), commandCaptor.getValue().regId());
        verify(attachmentCommandUseCase, never()).removeActive(any(), any(), any());
        verify(businessCardUpdateSystemLogUseCase).save(
                List.of(
                        SysLogBusinessCardDetailCode.NAME,
                        SysLogBusinessCardDetailCode.DISPLAY_STATUS,
                        SysLogBusinessCardDetailCode.BG_IMAGE),
                BUSINESS_ID,
                "New Business");
    }

    @Test
    @DisplayName("사업카드 수정 시 사업명이 변경되면 AUTHORITY 사업명도 함께 동기화한다")
    void update_withChangedBusinessName_updatesBusinessAuthorities() {
        // Given
        when(businessUpdatePort.findActiveBusinessById(BUSINESS_ID)).thenReturn(Optional.of(business));
        when(businessUpdatePort.existsActiveBusinessByNameAndIdNot("New Business", BUSINESS_ID)).thenReturn(false);
        when(attachmentQueryUseCase.findActive(AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(), BUSINESS_ID))
                .thenReturn(Optional.empty());

        // When
        businessUpdateService.update(
                new BusinessUpdateCommand(BUSINESS_ID, "New Business", false, false),
                null);

        // Then
        verify(authorityCommandUseCase).updateBusinessAuthorities(
                "B0001",
                "New Business",
                String.valueOf(USER_ID));
    }

    @Test
    @DisplayName("사업카드 수정 시 사업명이 같으면 AUTHORITY 동기화를 호출하지 않는다")
    void update_withSameBusinessName_doesNotUpdateBusinessAuthorities() {
        // Given
        when(businessUpdatePort.findActiveBusinessById(BUSINESS_ID)).thenReturn(Optional.of(business));
        when(businessUpdatePort.existsActiveBusinessByNameAndIdNot("Old Business", BUSINESS_ID)).thenReturn(false);
        when(attachmentQueryUseCase.findActive(AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(), BUSINESS_ID))
                .thenReturn(Optional.empty());

        // When
        businessUpdateService.update(
                new BusinessUpdateCommand(BUSINESS_ID, "Old Business", false, false),
                null);

        // Then
        verify(authorityCommandUseCase, never()).updateBusinessAuthorities(any(), any(), any());
    }

    @Test
    @DisplayName("사업카드 수정 시 이미지 제거 요청이면 이미지를 제거하고 변경 항목 로그를 처리한다")
    void update_withRemoveImage_softDeletesExistingImage() {
        // Given
        when(businessUpdatePort.findActiveBusinessById(BUSINESS_ID)).thenReturn(Optional.of(business));
        when(businessUpdatePort.existsActiveBusinessByNameAndIdNot("New Business", BUSINESS_ID)).thenReturn(false);
        when(attachmentQueryUseCase.findActive(AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(), BUSINESS_ID))
                .thenReturn(Optional.empty());

        // When
        BusinessUpdateResponse response = businessUpdateService.update(
                new BusinessUpdateCommand(BUSINESS_ID, "New Business", false, true),
                null);

        // Then
        assertNull(response.getImageUrl());
        verify(attachmentCommandUseCase).removeActive(
                AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(),
                BUSINESS_ID,
                String.valueOf(USER_ID));
        verify(attachmentCommandUseCase, never()).replaceActiveUpload(any(), any());
        verify(businessCardUpdateSystemLogUseCase).save(
                List.of(
                        SysLogBusinessCardDetailCode.NAME,
                        SysLogBusinessCardDetailCode.BG_IMAGE),
                BUSINESS_ID,
                "New Business");
    }

    @Test
    @DisplayName("사업카드 수정 시 이미지 제거와 이미지 업로드를 동시에 요청하면 INVALID_REQUEST 예외를 던진다")
    void update_withRemoveImageAndNewImage_throwsInvalidRequest() {
        // Given
        MockMultipartFile image = new MockMultipartFile(
                "image", "card.png", "image/png", new byte[]{1});

        // When
        CustomApiException exception = assertThrows(CustomApiException.class, () -> businessUpdateService.update(
                new BusinessUpdateCommand(BUSINESS_ID, "New Business", false, true),
                image));

        // Then
        assertEquals(BaseErrorCode.INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    @DisplayName("사업카드 수정 시 사업명이 중복되면 BUSINESS_DUPLICATE_NAME 예외를 던지고 로그를 남기지 않는다")
    void update_withDuplicateName_throwsBusinessDuplicateName() {
        // Given
        when(businessUpdatePort.findActiveBusinessById(BUSINESS_ID)).thenReturn(Optional.of(business));
        when(businessUpdatePort.existsActiveBusinessByNameAndIdNot("New Business", BUSINESS_ID)).thenReturn(true);

        // When
        CustomApiException exception = assertThrows(CustomApiException.class, () -> businessUpdateService.update(
                new BusinessUpdateCommand(BUSINESS_ID, "New Business", false, false),
                null));

        // Then
        assertEquals(BaseErrorCode.BUSINESS_DUPLICATE_NAME, exception.getErrorCode());
        verify(businessCardUpdateSystemLogUseCase, never()).save(any(), any(), any());
    }
}
