package com.lge.winx.biz.biznodes.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.biz.biznodes.api.dto.BusinessCreateResponse;
import com.lge.winx.biz.biznodes.api.dto.BusinessUpdateResponse;
import com.lge.winx.biz.biznodes.application.dto.BusinessCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.BusinessUpdateCommand;
import com.lge.winx.biz.biznodes.application.port.BusinessCardQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.BusinessCreateUseCase;
import com.lge.winx.biz.biznodes.application.port.BusinessUpdateUseCase;
import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.common.enums.AttachmentTypeCode;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MultipartFile;

@WebMvcTest(BusinessController.class)
@AutoConfigureMockMvc(addFilters = false)
class BusinessControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BusinessCardQueryUseCase businessCardQueryUseCase;

    @MockitoBean
    private BusinessCreateUseCase businessCreateUseCase;

    @MockitoBean
    private BusinessUpdateUseCase businessUpdateUseCase;

    @MockitoBean
    private TempInitiativeContextQueryUseCase tempInitiativeContextQueryUseCase;

    @MockitoBean
    private AttachmentQueryUseCase attachmentQueryUseCase;

    @Test
    void createBusiness_withMultipartRequest_returnsCreatedBusiness() throws Exception {
        MockMultipartFile image = new MockMultipartFile(
                "image",
                "card.png",
                MediaType.IMAGE_PNG_VALUE,
                new byte[]{1, 2, 3});

        when(businessCreateUseCase.create(eq(new BusinessCreateCommand("New Business", false)), any(MultipartFile.class)))
                .thenReturn(new BusinessCreateResponse(
                        10L,
                        "New Business",
                        false,
                        "/api/be/v2/businesses/10/image",
                        LocalDateTime.of(2026, 3, 16, 10, 0)));

        mockMvc.perform(multipart("/v2/businesses")
                        .file(image)
                        .param("businessName", "New Business")
                        .param("isHidden", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.businessId").value(10L))
                .andExpect(jsonPath("$.data.businessName").value("New Business"))
                .andExpect(jsonPath("$.data.file").value("/api/be/v2/businesses/10/image"));

        verify(businessCreateUseCase).create(eq(new BusinessCreateCommand("New Business", false)), any(MultipartFile.class));
    }

    @Test
    void updateBusiness_withMultipartRequest_returnsUpdatedBusiness() throws Exception {
        MockMultipartFile image = new MockMultipartFile(
                "image",
                "card.png",
                MediaType.IMAGE_PNG_VALUE,
                new byte[]{1, 2, 3});

        when(businessUpdateUseCase.update(eq(new BusinessUpdateCommand(10L, "Updated Business", true, false)),
                any(MultipartFile.class)))
                .thenReturn(new BusinessUpdateResponse(
                        10L,
                        "Updated Business",
                        true,
                        "/api/be/v2/businesses/10/image",
                        LocalDateTime.of(2026, 3, 17, 9, 0)));

        mockMvc.perform(multipart("/v2/businesses/{businessId}", 10L)
                        .file(image)
                        .param("businessName", "Updated Business")
                        .param("isHidden", "true")
                        .param("removeImage", "false")
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.businessId").value(10L))
                .andExpect(jsonPath("$.data.businessName").value("Updated Business"))
                .andExpect(jsonPath("$.data.imageUrl").value("/api/be/v2/businesses/10/image"));

        verify(businessUpdateUseCase).update(eq(new BusinessUpdateCommand(10L, "Updated Business", true, false)),
                any(MultipartFile.class));
    }

    @Test
    void getBusinessImage_returnsImageResource() throws Exception {
        Resource resource = new ByteArrayResource(new byte[]{1, 2, 3, 4}) {
            @Override
            public String getFilename() {
                return "card.png";
            }
        };

        when(attachmentQueryUseCase.loadActiveResource(AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(), 1L))
                .thenReturn(resource);

        mockMvc.perform(get("/v2/businesses/1/image"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(new byte[]{1, 2, 3, 4}));

        verify(attachmentQueryUseCase).loadActiveResource(AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(), 1L);
    }
}
