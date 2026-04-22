package com.lge.winx.common.application;

import com.lge.winx.common.application.port.PositionSyncUseCase;
import com.lge.winx.common.persistence.entity.Position;
import com.lge.winx.common.persistence.port.PositionCommandPort;
import com.lge.winx.common.persistence.port.PositionQueryPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PositionSyncService implements PositionSyncUseCase {

    private static final String CODE_PREFIX = "P";
    private static final int CODE_DIGITS = 6;

    private final PositionQueryPort positionQueryPort;
    private final PositionCommandPort positionCommandPort;

    @Override
    @Transactional
    public Position sync(String name, String nameEn, String actorId) {
        // 이름 기준으로 position을 찾고, 있으면 최신 값으로 동기화하고 없으면 신규 생성한다.
        String normalizedName = trimToNull(name);
        if (normalizedName == null) {
            log.warn("===> [PositionSyncService] position name is blank.");
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_POSITION_MAPPING_NOT_FOUND);
        }

        LocalDateTime now = AppClock.nowDateTime();
        Position position = positionQueryPort.findByName(normalizedName).orElseGet(Position::new);
        boolean isNew = position.getCode() == null;

        if (isNew) {
            int next = nextSequence();
            position.setCode(formatCode(next));
            position.setSortOrder(next);
            position.setRegId(actorId);
            position.setRegDtm(now);
            position.setUpdId(null);
            position.setUpdDtm(null);
            log.info("===> [PositionSyncService] create position. code={}, name={}",
                    position.getCode(), normalizedName);
        } else {
            if (position.getSortOrder() == null) {
                position.setSortOrder(parseNumericSuffix(position.getCode()));
            }
            position.setUpdId(actorId);
            position.setUpdDtm(now);
            log.info("===> [PositionSyncService] sync position. code={}, name={}",
                    position.getCode(), normalizedName);
        }

        position.setName(normalizedName);
        position.setNameEn(trimToNull(nameEn));
        position.setIsActive(true);
        return positionCommandPort.save(position);
    }

    private int nextSequence() {
        return positionQueryPort.findTopByCodePrefix(CODE_PREFIX)
                .map(position -> parseNumericSuffix(position.getCode()) + 1)
                .orElse(1);
    }

    private int parseNumericSuffix(String code) {
        if (code == null || !code.startsWith(CODE_PREFIX)) {
            return 0;
        }
        try {
            return Integer.parseInt(code.substring(CODE_PREFIX.length()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String formatCode(int sequence) {
        return CODE_PREFIX + String.format("%0" + CODE_DIGITS + "d", sequence);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
