package com.lge.winx.content.notice.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lge.winx.content.notice.application.port.NoticeCommandUseCase;
import com.lge.winx.content.notice.application.port.NoticeDeleteUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NoticeCommandController.class)
@AutoConfigureMockMvc(addFilters = false)
class NoticeCommandControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private NoticeCommandUseCase noticeCommandUseCase;

    @MockitoBean
    private NoticeDeleteUseCase noticeDeleteUseCase;

    // ======================== POST /v2/notices ========================

    @Test
    void createNotice_success() throws Exception {
        doNothing().when(noticeCommandUseCase).create(any(), any());

        mockMvc.perform(multipart("/v2/notices")
                        .file(requestPart(createBody())))
                .andExpect(status().isOk());

        verify(noticeCommandUseCase).create(any(), any());
    }

    @Test
    void createNotice_success_withFiles() throws Exception {
        doNothing().when(noticeCommandUseCase).create(any(), any());

        mockMvc.perform(multipart("/v2/notices")
                        .file(requestPart(createBody()))
                        .file(mockFile("file1.pdf"))
                        .file(mockFile("file2.pdf")))
                .andExpect(status().isOk());

        verify(noticeCommandUseCase).create(any(), any());
    }

    @Test
    void createNotice_fail_whenTitleBlank() throws Exception {
        Map<String, Object> body = Map.of(
                "title", "",
                "content", "내용",
                "startDate", LocalDate.now().toString(),
                "endDate", LocalDate.now().plusDays(7).toString()
        );

        mockMvc.perform(multipart("/v2/notices")
                        .file(requestPart(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createNotice_fail_whenRequiredFieldsMissing() throws Exception {
        mockMvc.perform(multipart("/v2/notices")
                        .file(requestPart(Map.of())))
                .andExpect(status().isBadRequest());
    }

    // ======================== PUT /v2/notices/{noticeId} ========================

    @Test
    void updateNotice_success() throws Exception {
        doNothing().when(noticeCommandUseCase).update(eq(1L), any(), any());

        mockMvc.perform(multipart(HttpMethod.PUT, "/v2/notices/1")
                        .file(requestPart(createBody())))
                .andExpect(status().isOk());

        verify(noticeCommandUseCase).update(eq(1L), any(), any());
    }

    @Test
    void updateNotice_success_withFiles() throws Exception {
        doNothing().when(noticeCommandUseCase).update(eq(1L), any(), any());

        mockMvc.perform(multipart(HttpMethod.PUT, "/v2/notices/1")
                        .file(requestPart(createBody()))
                        .file(mockFile("updated.pdf")))
                .andExpect(status().isOk());

        verify(noticeCommandUseCase).update(eq(1L), any(), any());
    }

    @Test
    void updateNotice_fail_whenContentBlank() throws Exception {
        Map<String, Object> body = Map.of(
                "title", "제목",
                "content", "",
                "startDate", LocalDate.now().toString(),
                "endDate", LocalDate.now().plusDays(7).toString()
        );

        mockMvc.perform(multipart(HttpMethod.PUT, "/v2/notices/1")
                        .file(requestPart(body)))
                .andExpect(status().isBadRequest());
    }

    // ======================== DELETE /v2/notices/{noticeId} ========================

    @Test
    void deleteNotice_success() throws Exception {
        doNothing().when(noticeDeleteUseCase).delete(1L);

        mockMvc.perform(delete("/v2/notices/1"))
                .andExpect(status().isOk());

        verify(noticeDeleteUseCase).delete(1L);
    }

    @Test
    void deleteNotice_fail_whenNoticeNotFound() throws Exception {
        doThrow(new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Notice not found: 999"))
                .when(noticeDeleteUseCase).delete(999L);

        mockMvc.perform(delete("/v2/notices/999"))
                .andExpect(status().isBadRequest());
    }

    // ======================== helpers ========================

    private MockMultipartFile requestPart(Object body) throws Exception {
        return new MockMultipartFile(
                "request", "", MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(body));
    }

    private MockMultipartFile mockFile(String filename) {
        return new MockMultipartFile("files", filename, "application/pdf", new byte[]{1, 2, 3});
    }

    private Map<String, Object> createBody() {
        return Map.of(
                "title", "테스트 공지",
                "content", "테스트 내용",
                "startDate", LocalDate.now().toString(),
                "endDate", LocalDate.now().plusDays(7).toString(),
                "status", true,
                "roleCodes", List.of("01", "02")
        );
    }
}
