package com.lge.winx.biz.biznodes.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.port.AuthorityCommandUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.attachment.application.dto.AttachmentSaveCommand;
import com.lge.winx.attachment.application.port.AttachmentCommandUseCase;
import com.lge.winx.biz.biznodes.api.dto.BusinessCreateResponse;
import com.lge.winx.biz.biznodes.application.dto.BusinessCreateCommand;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.BusinessCreatePort;
import com.lge.winx.biz.syslog.application.port.BusinessCardCreateSystemLogUseCase;
import com.lge.winx.biz.biznodes.support.BusinessImageUrls;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BusinessCreateServiceTest {

    private static final Long USER_ID = 100L;
    private static final Long BUSINESS_ID = 999L;
    private static final String BUSINESS_CODE = "B0001";

    @Mock
    private BusinessCreatePort businessCreatePort;
    @Mock
    private AuthorityCommandUseCase authorityCommandUseCase;
    @Mock
    private UserExistenceUseCase userExistenceUseCase;
    @Mock
    private AttachmentCommandUseCase attachmentCommandUseCase;
    @Mock
    private BusinessCardCreateSystemLogUseCase businessCardCreateSystemLogUseCase;

    @InjectMocks
    private BusinessCreateService businessCreateService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(USER_ID), "N/A", Collections.emptyList()));

        User admin = new User();
        admin.setId(USER_ID);
        admin.setIsActive(true);
        Mockito.lenient().when(userExistenceUseCase.findById(USER_ID)).thenReturn(Optional.of(admin));
        Mockito.lenient().when(businessCreatePort.existsActiveBusinessByName("New Business")).thenReturn(false);
        Mockito.lenient().when(businessCreatePort.getNextBusinessCode()).thenReturn(BUSINESS_CODE);


        Mockito.lenient().when(businessCreatePort.saveBusiness(any())).thenAnswer(invocation -> {
            NodeBusiness business = invocation.getArgument(0);
            ReflectionTestUtils.setField(business, "id", BUSINESS_ID);
            return business;
        });
        Mockito.lenient().when(businessCreatePort.saveModule(any())).thenAnswer(invocation -> {
            NodeModule module = invocation.getArgument(0);
            ReflectionTestUtils.setField(module, "id", 101L);
            return module;
        });
        Mockito.lenient().when(businessCreatePort.saveWorkstream(any())).thenAnswer(invocation -> {
            NodeWorkstream workstream = invocation.getArgument(0);
            ReflectionTestUtils.setField(workstream, "id", 102L);
            return workstream;
        });
        Mockito.lenient().when(businessCreatePort.saveProject(any())).thenAnswer(invocation -> {
            NodeProject project = invocation.getArgument(0);
            ReflectionTestUtils.setField(project, "id", 103L);
            return project;
        });
        Mockito.lenient().when(businessCreatePort.saveInitiative(any())).thenAnswer(invocation -> {
            NodeInitiative initiative = invocation.getArgument(0);
            ReflectionTestUtils.setField(initiative, "id", 104L);
            return initiative;
        });
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("사업카드 생성 시 이미지가 있으면 사업 생성과 이미지 업로드, 생성 로그를 처리한다")
    void create_withImage_savesBusinessAndUploadsCardImage() {
        // Given
        MockMultipartFile image = new MockMultipartFile(
                "image", "card.png", "image/png", new byte[]{1, 2, 3});

        // When
        BusinessCreateResponse response = businessCreateService.create(
                new BusinessCreateCommand("  New Business  ", false),
                image);

        // Then
        assertEquals(BUSINESS_ID, response.getBusinessId());
        assertEquals("New Business", response.getBusinessName());
        assertEquals(Boolean.FALSE, response.getIsHidden());
        assertEquals(BusinessImageUrls.of(BUSINESS_ID), response.getFile());
        assertNotNull(response.getRegDtm());

        verify(businessCreatePort).existsActiveBusinessByName("New Business");
        verify(authorityCommandUseCase).createBusinessAuthorities(BUSINESS_CODE, "New Business", String.valueOf(USER_ID));
        verify(businessCardCreateSystemLogUseCase).save(BUSINESS_ID, "New Business");

        ArgumentCaptor<AttachmentSaveCommand> commandCaptor = ArgumentCaptor.forClass(AttachmentSaveCommand.class);
        verify(attachmentCommandUseCase).saveUpload(commandCaptor.capture(), eq(image));
        assertEquals(AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(), commandCaptor.getValue().attachTypeCode());
        assertEquals(BUSINESS_ID, commandCaptor.getValue().refId());
        assertEquals(String.valueOf(USER_ID), commandCaptor.getValue().regId());
    }

    @Test
    @DisplayName("사업카드 생성 시 이미지가 없으면 이미지 업로드 없이 생성 로그만 처리한다")
    void create_withoutImage_doesNotUploadCardImage() {
        // Given

        // When
        BusinessCreateResponse response = businessCreateService.create(
                new BusinessCreateCommand("New Business", true),
                null);

        // Then
        assertEquals(BUSINESS_ID, response.getBusinessId());
        assertEquals(Boolean.TRUE, response.getIsHidden());
        assertEquals(null, response.getFile());

        verify(attachmentCommandUseCase, never()).saveUpload(any(), any());
        verify(businessCardCreateSystemLogUseCase).save(BUSINESS_ID, "New Business");
    }

    @Test
    @DisplayName("사업카드 생성 시 사업명이 중복되면 BUSINESS_DUPLICATE_NAME 예외를 던진다")
    void create_withDuplicateName_throwsBusinessDuplicateName() {
        // Given
        when(businessCreatePort.existsActiveBusinessByName("New Business")).thenReturn(true);

        // When
        CustomApiException exception = org.junit.jupiter.api.Assertions.assertThrows(
                CustomApiException.class,
                () -> businessCreateService.create(new BusinessCreateCommand("New Business", false), null));

        // Then
        assertEquals(BaseErrorCode.BUSINESS_DUPLICATE_NAME, exception.getErrorCode());
        verify(attachmentCommandUseCase, never()).saveUpload(any(), any());
        verify(businessCardCreateSystemLogUseCase, never()).save(any(), any());
    }
}
