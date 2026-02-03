package com.lge.winx.biz.measure.nodemeasure.domain;

import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepositoryTmp;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TrackingIdService implements TrackingIdGenerator {

    private static final int MAX_RETRIES = 5;

    private final NodeMeasureRepositoryTmp nodeMeasureRepositoryTmp;

    @Override
    public String generate() {
        for (int i = 0; i < MAX_RETRIES; i++) {
            String candidate = createCandidate();
            if (!nodeMeasureRepositoryTmp.existsByTrackingId(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Failed to generate unique trackingId after retries");
    }

    private String createCandidate() {
        int number = ThreadLocalRandom.current().nextInt(0, 100000);
        return "M" + String.format("%05d", number);
    }
}
