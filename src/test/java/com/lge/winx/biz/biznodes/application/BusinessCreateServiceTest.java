package com.lge.winx.biz.biznodes.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.port.UserBusinessCommandUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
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
import com.lge.winx.biz.biznodes.support.BusinessImageUrls;
import com.lge.winx.common.enums.AttachmentTypeCode;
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
class BusinessCreateServiceTest {

    private static final Long USER_ID = 100L;
    private static final Long BUSINESS_ID = 999L;

    @Mock
    private BusinessCreatePort businessCreatePort;
    @Mock
    private UserBusinessCommandUseCase userBusinessCommandUseCase;
    @Mock
    private UserExistenceUseCase userExistenceUseCase;
    @Mock
    private AttachmentCommandUseCase attachmentCommandUseCase;

    @InjectMocks
    private BusinessCreateService businessCreateService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(USER_ID), "N/A", Collections.emptyList()));

        User admin = new User();
        admin.setId(USER_ID);
        admin.setIsAdmin(true);
        admin.setIsActive(true);
        when(userExistenceUseCase.findById(USER_ID)).thenReturn(Optional.of(admin));
        when(businessCreatePort.existsActiveBusinessByName("New Business")).thenReturn(false);

        when(businessCreatePort.saveBusiness(any())).thenAnswer(invocation -> {
            NodeBusiness business = invocation.getArgument(0);
            ReflectionTestUtils.setField(business, "id", BUSINESS_ID);
            return business;
        });
        when(businessCreatePort.saveModule(any())).thenAnswer(invocation -> {
            NodeModule module = invocation.getArgument(0);
            ReflectionTestUtils.setField(module, "id", 101L);
            return module;
        });
        when(businessCreatePort.saveWorkstream(any())).thenAnswer(invocation -> {
            NodeWorkstream workstream = invocation.getArgument(0);
            ReflectionTestUtils.setField(workstream, "id", 102L);
            return workstream;
        });
        when(businessCreatePort.saveProject(any())).thenAnswer(invocation -> {
            NodeProject project = invocation.getArgument(0);
            ReflectionTestUtils.setField(project, "id", 103L);
            return project;
        });
        when(businessCreatePort.saveInitiative(any())).thenAnswer(invocation -> {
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
    void create_withImage_savesBusinessAndUploadsCardImage() {
        MockMultipartFile image = new MockMultipartFile(
                "image", "card.png", "image/png", new byte[]{1, 2, 3});

        BusinessCreateResponse response = businessCreateService.create(
                new BusinessCreateCommand("  New Business  ", false),
                image);

        assertEquals(BUSINESS_ID, response.getBusinessId());
        assertEquals("New Business", response.getBusinessName());
        assertEquals(Boolean.FALSE, response.getIsHidden());
        assertEquals(BusinessImageUrls.of(BUSINESS_ID), response.getFile());
        assertNotNull(response.getRegDtm());

        verify(businessCreatePort).existsActiveBusinessByName("New Business");
        verify(userBusinessCommandUseCase).assignRole(USER_ID, BUSINESS_ID, Role.ADMIN.getCode(), String.valueOf(USER_ID));

        ArgumentCaptor<AttachmentSaveCommand> commandCaptor = ArgumentCaptor.forClass(AttachmentSaveCommand.class);
        verify(attachmentCommandUseCase).saveUpload(commandCaptor.capture(), eq(image));
        assertEquals(AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(), commandCaptor.getValue().attachTypeCode());
        assertEquals(BUSINESS_ID, commandCaptor.getValue().refId());
        assertEquals(String.valueOf(USER_ID), commandCaptor.getValue().regId());
    }

    @Test
    void create_withoutImage_doesNotUploadCardImage() {
        BusinessCreateResponse response = businessCreateService.create(
                new BusinessCreateCommand("New Business", true),
                null);

        assertEquals(BUSINESS_ID, response.getBusinessId());
        assertEquals(Boolean.TRUE, response.getIsHidden());
        assertEquals(null, response.getFile());

        verify(attachmentCommandUseCase, never()).saveUpload(any(), any());
    }
}
