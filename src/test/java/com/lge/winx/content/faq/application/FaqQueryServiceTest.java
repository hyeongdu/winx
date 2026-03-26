package com.lge.winx.content.faq.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.content.faq.api.dto.FaqCategoryListResponse;
import com.lge.winx.content.faq.api.dto.FaqListResponse;
import com.lge.winx.content.faq.persistence.entity.Faq;
import com.lge.winx.content.faq.persistence.entity.FaqCategory;
import com.lge.winx.content.faq.persistence.port.FaqCategoryQueryPort;
import com.lge.winx.content.faq.persistence.port.FaqQueryPort;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FaqQueryServiceTest {

    @Mock
    private FaqCategoryQueryPort faqCategoryQueryPort;

    @Mock
    private FaqQueryPort faqQueryPort;

    @InjectMocks
    private FaqQueryService faqQueryService;

    @Test
    @DisplayName("FAQ 전체 조회 시 카테고리별 FAQ 목록을 그룹으로 응답한다")
    void getFaqList_returnsFaqsGroupedByCategory() throws Exception {
        // Given
        FaqCategory accountCategory = FaqCategory.create("C0001", "계정", "100", LocalDateTime.now());
        FaqCategory reportCategory = FaqCategory.create("C0002", "리포트", "100", LocalDateTime.now());
        Faq faq1 = createFaq(1L, "C0001", "비밀번호를 변경하려면?", "설정에서 변경합니다.");
        Faq faq2 = createFaq(2L, "C0002", "리포트를 다운로드하려면?", "다운로드 버튼을 사용합니다.");
        Faq orphanFaq = createFaq(3L, "C9999", "없는 카테고리 FAQ", "스킵되어야 합니다.");
        when(faqCategoryQueryPort.findAllOrdered()).thenReturn(List.of(accountCategory, reportCategory));
        when(faqQueryPort.findAllOrdered()).thenReturn(List.of(faq1, faq2, orphanFaq));

        // When
        FaqListResponse result = faqQueryService.getFaqList();

        // Then
        assertThat(result.getCategories()).hasSize(2);
        assertThat(result.getCategories().get(0).getCategoryCode()).isEqualTo("C0001");
        assertThat(result.getCategories().get(0).getFaqs()).hasSize(1);
        assertThat(result.getCategories().get(0).getFaqs().get(0).getQuestion()).isEqualTo("비밀번호를 변경하려면?");
        assertThat(result.getCategories().get(1).getCategoryCode()).isEqualTo("C0002");
        assertThat(result.getCategories().get(1).getFaqs()).hasSize(1);
        assertThat(result.getCategories().get(1).getFaqs().get(0).getQuestion()).isEqualTo("리포트를 다운로드하려면?");
        verify(faqCategoryQueryPort).findAllOrdered();
        verify(faqQueryPort).findAllOrdered();
    }

    @Test
    @DisplayName("FAQ 관리용 카테고리 목록 조회 시 정렬된 카테고리 옵션을 응답한다")
    void getAdminCategoryList_returnsOrderedCategoryOptions() {
        // Given
        when(faqCategoryQueryPort.findAllOrdered()).thenReturn(List.of(
                FaqCategory.create("C0001", "계정", "100", LocalDateTime.now()),
                FaqCategory.create("C0002", "리포트", "100", LocalDateTime.now())));

        // When
        FaqCategoryListResponse result = faqQueryService.getAdminCategoryList();

        // Then
        assertThat(result.getCategories()).hasSize(2);
        assertThat(result.getCategories().get(0).getCategoryCode()).isEqualTo("C0001");
        assertThat(result.getCategories().get(0).getCategoryName()).isEqualTo("계정");
        assertThat(result.getCategories().get(1).getCategoryCode()).isEqualTo("C0002");
        assertThat(result.getCategories().get(1).getCategoryName()).isEqualTo("리포트");
        verify(faqCategoryQueryPort).findAllOrdered();
    }

    private Faq createFaq(Long id, String categoryCode, String question, String answer) throws Exception {
        Faq faq = Faq.create(categoryCode, question, answer, "100", LocalDateTime.now());
        Field idField = Faq.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(faq, id);
        return faq;
    }
}
