package com.lge.winx.biz.freezing.application;

import com.lge.winx.biz.freezing.api.dto.response.FreezingOverallResponse;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActiveFreezingQueryServiceTest {

    @Mock
    private FreezingOverallRepository freezingOverallRepository;

    @InjectMocks
    private ActiveFreezingQueryService activeFreezingQueryService;

    @Test
    void getActiveFreezingOverall_returnsStartDateAndEndDate() {
        LocalDateTime now = LocalDateTime.of(2026, 3, 10, 12, 0);
        LocalDateTime startDate = LocalDateTime.of(2026, 3, 1, 0, 0);
        LocalDateTime endDate = LocalDateTime.of(2026, 3, 31, 23, 59);

        FreezingOverall entity = new FreezingOverall();
        entity.setStartDate(startDate);
        entity.setEndDate(endDate);

        try (MockedStatic<AppClock> appClock = mockStatic(AppClock.class)) {
            appClock.when(AppClock::nowDateTime).thenReturn(now);
            when(freezingOverallRepository.findActiveFreezingOverall(1L, now))
                    .thenReturn(Optional.of(entity));

            FreezingOverallResponse response = activeFreezingQueryService.getActiveFreezingOverall(1L);

            assertNotNull(response);
            assertEquals(startDate, response.getStartDate());
            assertEquals(endDate, response.getEndDate());
        }
    }

    @Test
    void getActiveFreezingOverall_returnsNullDatesWhenNoData() {
        LocalDateTime now = LocalDateTime.of(2026, 3, 10, 12, 0);

        try (MockedStatic<AppClock> appClock = mockStatic(AppClock.class)) {
            appClock.when(AppClock::nowDateTime).thenReturn(now);
            when(freezingOverallRepository.findActiveFreezingOverall(1L, now))
                    .thenReturn(Optional.empty());

            FreezingOverallResponse response = activeFreezingQueryService.getActiveFreezingOverall(1L);

            assertNotNull(response);
            assertNull(response.getStartDate());
            assertNull(response.getEndDate());
        }
    }

    @Test
    void getActiveFreezingOverall_throwsWhenBusinessIdIsNull() {
        assertThrows(CustomApiException.class,
                () -> activeFreezingQueryService.getActiveFreezingOverall(null));
    }
}
