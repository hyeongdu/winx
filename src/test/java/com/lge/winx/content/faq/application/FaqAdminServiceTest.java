package com.lge.winx.content.faq.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.syslog.application.port.FaqSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.content.faq.api.dto.CreateFaqCategoryRequest;
import com.lge.winx.content.faq.api.dto.CreateFaqRequest;
import com.lge.winx.content.faq.api.dto.FaqCommandResponse;
import com.lge.winx.content.faq.api.dto.UpdateFaqRequest;
import com.lge.winx.content.faq.persistence.entity.Faq;
import com.lge.winx.content.faq.persistence.entity.FaqCategory;
import com.lge.winx.content.faq.persistence.port.FaqCategoryCommandPort;
import com.lge.winx.content.faq.persistence.port.FaqCategoryQueryPort;
import com.lge.winx.content.faq.persistence.port.FaqCommandPort;
import com.lge.winx.content.faq.persistence.port.FaqQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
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
class FaqAdminServiceTest {

    @Mock
    private UserExistenceUseCase userExistenceUseCase;

    @Mock
    private FaqCategoryQueryPort faqCategoryQueryPort;

    @Mock
    private FaqCategoryCommandPort faqCategoryCommandPort;

    @Mock
    private FaqQueryPort faqQueryPort;

    @Mock
    private FaqCommandPort faqCommandPort;

    @Mock
    private FaqSystemLogUseCase faqSystemLogUseCase;

    @InjectMocks
    private FaqAdminService faqAdminService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("FAQ 카테고리 등록 시 중복 이름이면 예외를 던진다")
    void createCategory_throwsExceptionWhenCategoryNameIsDuplicated() {
        // Given
        mockAdminUser();
        CreateFaqCategoryRequest request = new CreateFaqCategoryRequest();
        request.setName("계정");
        when(faqCategoryQueryPort.existsByName("계정")).thenReturn(true);

        // When
        CustomApiException ex = assertThrows(CustomApiException.class, () -> faqAdminService.createCategory(request));

        // Then
        assertThat(ex.getErrorCode()).isEqualTo(BaseErrorCode.FAQ_CATEGORY_DUPLICATE_NAME);
        verify(faqCategoryCommandPort, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("FAQ 등록 시 신규 FAQ를 저장하고 생성 로그를 남긴다")
    void createFaq_savesFaqAndWritesCreateLog() throws Exception {
        // Given
        mockAdminUser();
        CreateFaqRequest request = new CreateFaqRequest();
        request.setFaqCategoryCode("C0001");
        request.setQuestion("  비밀번호를 변경하려면?  ");
        request.setAnswer("  설정에서 변경합니다.  ");
        when(faqCategoryQueryPort.existsById("C0001")).thenReturn(true);
        when(faqCommandPort.save(any(Faq.class))).thenAnswer(invocation -> {
            Faq faq = invocation.getArgument(0);
            Field idField = Faq.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(faq, 101L);
            return faq;
        });

        // When
        FaqCommandResponse result = faqAdminService.createFaq(request);

        // Then
        assertThat(result.getId()).isEqualTo(101L);
        assertThat(result.getQuestion()).isEqualTo("비밀번호를 변경하려면?");
        assertThat(result.getAnswer()).isEqualTo("설정에서 변경합니다.");
        verify(faqCommandPort).save(any(Faq.class));
        verify(faqSystemLogUseCase).save(SystemLogActionTypeCode.CREATE, "비밀번호를 변경하려면?");
    }

    @Test
    @DisplayName("FAQ 수정 시 FAQ 내용을 갱신하고 수정 로그를 남긴다")
    void updateFaq_updatesFaqAndWritesUpdateLog() {
        // Given
        mockAdminUser();
        Faq faq = Faq.create("C0001", "기존 질문", "기존 답변", "100", LocalDateTime.now());
        UpdateFaqRequest request = new UpdateFaqRequest();
        request.setFaqCategoryCode("C0002");
        request.setQuestion("  수정 질문  ");
        request.setAnswer("  수정 답변  ");
        when(faqQueryPort.findById(101L)).thenReturn(Optional.of(faq));
        when(faqCategoryQueryPort.existsById("C0002")).thenReturn(true);

        // When
        FaqCommandResponse result = faqAdminService.updateFaq(101L, request);

        // Then
        assertThat(result.getFaqCategoryCode()).isEqualTo("C0002");
        assertThat(result.getQuestion()).isEqualTo("수정 질문");
        assertThat(result.getAnswer()).isEqualTo("수정 답변");
        assertThat(faq.getUpdId()).isEqualTo("100");
        assertThat(faq.getUpdDtm()).isNotNull();
        verify(faqSystemLogUseCase).save(SystemLogActionTypeCode.UPDATE, "수정 질문");
    }

    @Test
    @DisplayName("FAQ 카테고리 삭제 시 하위 FAQ 삭제 로그를 남긴다")
    void deleteCategory_deletesCategoryAndWritesDeleteLogsForChildFaqs() {
        // Given
        mockAdminUser();
        FaqCategory category = FaqCategory.create("C0001", "계정", "100", LocalDateTime.now());
        Faq faq1 = Faq.create("C0001", "질문1", "답변1", "100", LocalDateTime.now());
        Faq faq2 = Faq.create("C0001", "질문2", "답변2", "100", LocalDateTime.now());
        when(faqCategoryQueryPort.findById("C0001")).thenReturn(Optional.of(category));
        when(faqQueryPort.findAllByCategoryCode("C0001")).thenReturn(List.of(faq1, faq2));

        // When
        faqAdminService.deleteCategory("C0001");

        // Then
        verify(faqCategoryCommandPort).delete(category);
        verify(faqSystemLogUseCase).save(SystemLogActionTypeCode.DELETE, "질문1");
        verify(faqSystemLogUseCase).save(SystemLogActionTypeCode.DELETE, "질문2");
    }

    private void mockAdminUser() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("100", "N/A"));
        User user = new User();
        user.setId(100L);
        user.setIsAdmin(true);
        when(userExistenceUseCase.findById(100L)).thenReturn(Optional.of(user));
    }
}
