package com.lge.winx.biz.measure.nodemeasure.domain;

import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepositoryTmp;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TrackingIdService implements TrackingIdGenerator {

    private static final String PREFIX = "M";
    private static final int NUMBER_LENGTH = 5;
    private static final int MAX_RETRIES = 5;

    private final NodeMeasureRepositoryTmp nodeMeasureRepositoryTmp;

    @Override
    public String generate() {
        for (int i = 0; i < MAX_RETRIES; i++) {
            // 매 시도마다 MAX를 다시 읽어 동시 삽입을 반영
            int next = nodeMeasureRepositoryTmp.findMaxTrackingId()
                    .map(this::parseNumber)
                    .orElse(0) + 1;
            String candidate = PREFIX + String.format("%0" + NUMBER_LENGTH + "d", next);
            if (!nodeMeasureRepositoryTmp.existsByTrackingId(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Failed to generate unique trackingId after retries");
    }

    private int parseNumber(String trackingId) {
        // "M00001" → 숫자 부분만 파싱
        try {
            return Integer.parseInt(trackingId.substring(PREFIX.length()));
        } catch (NumberFormatException | IndexOutOfBoundsException e) {
            return 0;
        }
    }
}
