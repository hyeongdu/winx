package com.lge.winx.biz.biznodes.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.repository.UserJpaRepository;
import com.lge.winx.biz.biznodes.api.dto.BusinessCardResponse;
import com.lge.winx.biz.biznodes.application.port.BusinessCardQueryUseCase;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class BusinessCardQueryServiceIntegrationTest {

    private static final Long ADMIN_USER_ID = 1L;
    private static final Long PMO_USER_ID = 2L;

    @Autowired
    private BusinessCardQueryUseCase businessCardQueryUseCase;

    @Autowired
    private UserJpaRepository userJpaRepository;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Admin이면 숨김 여부와 무관하게 모든 사업 카드가 노출된다")
    void getBusinessCards_admin() {
        User admin = userJpaRepository.findById(ADMIN_USER_ID)
                .orElseThrow(() -> new IllegalStateException("Admin user not found: " + ADMIN_USER_ID));
        assertEquals(Boolean.TRUE, admin.getIsAdmin(), "Admin user isAdmin should be true");

        setAuthentication(ADMIN_USER_ID);

        List<BusinessCardResponse> result = businessCardQueryUseCase.getBusinessCards();
        System.out.println("[admin] result size=" + result.size() + " -> " + result);

        assertEquals(4, result.size());
        assertTrue(result.stream().allMatch(card -> card.getIsMyBusiness() != null));
    }

    @Test
    @DisplayName("Admin이 아니면 숨김 처리된 사업을 제외한 전체 사업 카드가 노출된다")
    void getBusinessCards_nonAdmin() {
        User pmo = userJpaRepository.findById(PMO_USER_ID)
                .orElseThrow(() -> new IllegalStateException("PMO user not found: " + PMO_USER_ID));
        assertEquals(Boolean.FALSE, pmo.getIsAdmin());

        setAuthentication(PMO_USER_ID);

        List<BusinessCardResponse> result = businessCardQueryUseCase.getBusinessCards();
        System.out.println("[non-admin] result size=" + result.size() + " -> " + result);

        assertEquals(3, result.size());
        assertTrue(result.stream().allMatch(card -> card.getIsMyBusiness() != null));
    }

    private void setAuthentication(Long userId) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(String.valueOf(userId),
                "N/A", List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
