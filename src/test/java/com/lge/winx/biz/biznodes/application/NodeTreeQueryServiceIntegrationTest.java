package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.api.dto.NodeTreeResponse;
import com.lge.winx.biz.biznodes.application.port.NodeTreeQueryUseCase;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("local")
@Transactional
class NodeTreeQueryServiceIntegrationTest {

    @Autowired
    private NodeTreeQueryUseCase nodeTreeQueryUseCase;

    @Test
    @DisplayName("ADMIN(userId=1) can query node tree with function_code=03")
    @WithMockUser(username = "1")
    void getTree_admin_success() {
        setPrincipal("1");
        assertDoesNotThrow(() -> {
            NodeTreeResponse tree = nodeTreeQueryUseCase.getTree(1L, 2026);
            System.out.println("nodeTree(admin)=" + tree);
        });
    }

    @Test
    @DisplayName("MEASURE_OWNER(userId=8) cannot query node tree with function_code=03")
    @WithMockUser(username = "8")
    void getTree_measureOwner_forbidden() {
        setPrincipal("8");
        assertThrows(AccessDeniedException.class, () -> nodeTreeQueryUseCase.getTree(1L, 2026));
    }

    private void setPrincipal(String userId) {
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                userId,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_AUTHENTICATED")));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
