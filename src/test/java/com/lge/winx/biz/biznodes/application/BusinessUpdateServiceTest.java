package com.lge.winx.biz.biznodes.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import com.lge.winx.attachment.application.dto.AttachmentSaveCommand;
import com.lge.winx.attachment.application.port.AttachmentCommandUseCase;
import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.biz.biznodes.api.dto.BusinessUpdateResponse;
import com.lge.winx.biz.biznodes.application.dto.BusinessUpdateCommand;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.port.BusinessUpdatePort;
import com.lge.winx.biz.biznodes.support.BusinessImageUrls;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
    private AttachmentCommandUseCase attachmentCommandUseCase;
    @Mock
    private AttachmentQueryUseCase attachmentQueryUseCase;

    @InjectMocks
    private BusinessUpdateService businessUpdateService;

    private NodeBusiness business;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(USER_ID), "N/A", Collections.emptyList()));

        business = new NodeBusiness();
        ReflectionTestUtils.setField(business, "id", BUSINESS_ID);
        business.setName("Old Business");
        business.setIsHidden(false);
        business.setIsActive(true);

    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void update_withNewImage_replacesActiveUploadAndReturnsImageUrl() {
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

        BusinessUpdateResponse response = businessUpdateService.update(
                new BusinessUpdateCommand(BUSINESS_ID, "  New Business  ", true, false),
                image);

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
    }

    @Test
    void update_withRemoveImage_softDeletesExistingImage() {
        when(businessUpdatePort.findActiveBusinessById(BUSINESS_ID)).thenReturn(Optional.of(business));
        when(businessUpdatePort.existsActiveBusinessByNameAndIdNot("New Business", BUSINESS_ID)).thenReturn(false);
        when(attachmentQueryUseCase.findActive(AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(), BUSINESS_ID))
                .thenReturn(Optional.empty());

        BusinessUpdateResponse response = businessUpdateService.update(
                new BusinessUpdateCommand(BUSINESS_ID, "New Business", false, true),
                null);

        assertNull(response.getImageUrl());
        verify(attachmentCommandUseCase).removeActive(
                AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(),
                BUSINESS_ID,
                String.valueOf(USER_ID));
        verify(attachmentCommandUseCase, never()).replaceActiveUpload(any(), any());
    }

    @Test
    void update_withRemoveImageAndNewImage_throwsInvalidRequest() {
        MockMultipartFile image = new MockMultipartFile(
                "image", "card.png", "image/png", new byte[]{1});

        CustomApiException exception = assertThrows(CustomApiException.class, () -> businessUpdateService.update(
                new BusinessUpdateCommand(BUSINESS_ID, "New Business", false, true),
                image));

        assertEquals(BaseErrorCode.INVALID_REQUEST, exception.getErrorCode());
    }

    @Test
    void update_withDuplicateName_throwsBusinessDuplicateName() {
        when(businessUpdatePort.findActiveBusinessById(BUSINESS_ID)).thenReturn(Optional.of(business));
        when(businessUpdatePort.existsActiveBusinessByNameAndIdNot("New Business", BUSINESS_ID)).thenReturn(true);

        CustomApiException exception = assertThrows(CustomApiException.class, () -> businessUpdateService.update(
                new BusinessUpdateCommand(BUSINESS_ID, "New Business", false, false),
                null));

        assertEquals(BaseErrorCode.BUSINESS_DUPLICATE_NAME, exception.getErrorCode());
    }
}
