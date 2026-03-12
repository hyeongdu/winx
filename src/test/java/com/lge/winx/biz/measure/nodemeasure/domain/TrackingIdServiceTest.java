package com.lge.winx.biz.measure.nodemeasure.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepositoryTmp;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TrackingIdServiceTest {

    @Mock
    private NodeMeasureRepositoryTmp nodeMeasureRepositoryTmp;

    @InjectMocks
    private TrackingIdService trackingIdService;

    @Test
    @DisplayName("DB에 데이터가 없으면 M00001을 반환한다")
    void generate_emptyDb_returnsM00001() {
        // given
        when(nodeMeasureRepositoryTmp.findMaxTrackingId()).thenReturn(Optional.empty());
        when(nodeMeasureRepositoryTmp.existsByTrackingId("M00001")).thenReturn(false);

        // when
        String result = trackingIdService.generate();

        // then
        assertThat(result).isEqualTo("M00001");
    }

    @Test
    @DisplayName("MAX가 M00042이면 M00043을 반환한다")
    void generate_maxIsM00042_returnsM00043() {
        // given
        when(nodeMeasureRepositoryTmp.findMaxTrackingId()).thenReturn(Optional.of("M00042"));
        when(nodeMeasureRepositoryTmp.existsByTrackingId("M00043")).thenReturn(false);

        // when
        String result = trackingIdService.generate();

        // then
        assertThat(result).isEqualTo("M00043");
    }

    @Test
    @DisplayName("첫 시도에서 candidate가 이미 존재하면 MAX를 재조회해 다음 번호를 반환한다")
    void generate_firstCandidateExists_retriesAndReturnsNext() {
        // given
        // 1차 시도: MAX=42 → M00043 존재 → 충돌
        // 2차 시도: MAX=43 (동시 삽입 반영) → M00044 없음 → 성공
        when(nodeMeasureRepositoryTmp.findMaxTrackingId())
                .thenReturn(Optional.of("M00042"))
                .thenReturn(Optional.of("M00043"));
        when(nodeMeasureRepositoryTmp.existsByTrackingId("M00043")).thenReturn(true);
        when(nodeMeasureRepositoryTmp.existsByTrackingId("M00044")).thenReturn(false);

        // when
        String result = trackingIdService.generate();

        // then
        assertThat(result).isEqualTo("M00044");
        // MAX 조회가 정확히 2번 호출됐는지 확인 (retry마다 재조회)
        verify(nodeMeasureRepositoryTmp, times(2)).findMaxTrackingId();
    }

    @Test
    @DisplayName("MAX_RETRIES(5)번 모두 충돌하면 IllegalStateException이 발생한다")
    void generate_allRetriesExhausted_throwsIllegalStateException() {
        // given - 5번 시도 모두 candidate가 이미 존재
        when(nodeMeasureRepositoryTmp.findMaxTrackingId()).thenReturn(Optional.of("M00042"));
        when(nodeMeasureRepositoryTmp.existsByTrackingId("M00043")).thenReturn(true);

        // when & then
        assertThatThrownBy(() -> trackingIdService.generate())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to generate unique trackingId after retries");

        verify(nodeMeasureRepositoryTmp, times(5)).findMaxTrackingId();
    }

    @Test
    @DisplayName("파싱할 수 없는 MAX 형식이면 0으로 fallback해 M00001을 반환한다")
    void generate_malformedMaxTrackingId_fallbackToZero() {
        // given
        when(nodeMeasureRepositoryTmp.findMaxTrackingId()).thenReturn(Optional.of("MXXXXX"));
        when(nodeMeasureRepositoryTmp.existsByTrackingId("M00001")).thenReturn(false);

        // when
        String result = trackingIdService.generate();

        // then
        assertThat(result).isEqualTo("M00001");
    }

    @Test
    @DisplayName("생성된 trackingId는 'M' + 5자리 숫자 형식이다")
    void generate_resultFormat_isPrefixPlusFiveDigits() {
        // given
        when(nodeMeasureRepositoryTmp.findMaxTrackingId()).thenReturn(Optional.of("M00008"));
        when(nodeMeasureRepositoryTmp.existsByTrackingId("M00009")).thenReturn(false);

        // when
        String result = trackingIdService.generate();

        // then
        assertThat(result).matches("M\\d{5}");
        assertThat(result).isEqualTo("M00009");
    }
}
