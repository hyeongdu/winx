package com.lge.winx.account.access.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.access.persistence.entity.UserBusiness;
import com.lge.winx.account.access.persistence.repository.UserBusinessRepository;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("local")
@Transactional
class UserBusinessRoleQueryServiceIntegrationTest {

    @Autowired
    private UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;

    @Test
    @DisplayName("Local DB lookup for RoleCode")
    void findRoleCode_returnsRole() {

        Optional<String> roleCode = userBusinessRoleQueryUseCase.findRoleCode(1L, 1L);

        assertTrue(roleCode.isPresent());
        assertEquals("06", roleCode.get());
    }
}
