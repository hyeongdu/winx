package com.lge.winx.biz.freezing.application;

import com.lge.winx.biz.freezing.persistence.entity.FreezingOverall;
import com.lge.winx.biz.freezing.persistence.repository.FreezingOverallRepository;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FreezingActiveCheckServiceTest {

    @Mock
    private FreezingOverallRepository freezingOverallRepository;

    @InjectMocks
    private FreezingActiveCheckService freezingActiveCheckService;

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 10, 12, 0);

    @Test
    void isFreezingActive_returnsTrueWhenDataExists() {
        try (MockedStatic<AppClock> appClock = mockStatic(AppClock.class)) {
            appClock.when(AppClock::nowDateTime).thenReturn(NOW);
            when(freezingOverallRepository.findActiveFreezingOverall(1L, NOW))
                    .thenReturn(Optional.of(new FreezingOverall()));

            assertTrue(freezingActiveCheckService.isFreezingActive(1L));
        }
    }

    @Test
    void isFreezingActive_returnsFalseWhenNoData() {
        try (MockedStatic<AppClock> appClock = mockStatic(AppClock.class)) {
            appClock.when(AppClock::nowDateTime).thenReturn(NOW);
            when(freezingOverallRepository.findActiveFreezingOverall(1L, NOW))
                    .thenReturn(Optional.empty());

            assertFalse(freezingActiveCheckService.isFreezingActive(1L));
        }
    }

    @Test
    void isFreezingActive_throwsWhenBusinessIdIsNull() {
        assertThrows(CustomApiException.class,
                () -> freezingActiveCheckService.isFreezingActive(null));
    }
}
