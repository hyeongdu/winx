package com.lge.winx.common.application;

import com.lge.winx.common.application.port.PositionDailySyncUseCase;
import com.lge.winx.common.constants.SystemConstant;
import com.lge.winx.common.persistence.dto.NamePairDto;
import com.lge.winx.common.persistence.entity.Position;
import com.lge.winx.common.persistence.port.IamUserQueryPort;
import com.lge.winx.common.persistence.port.PositionCommandPort;
import com.lge.winx.common.persistence.port.PositionQueryPort;
import com.lge.winx.shared.AppClock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PositionDailySyncService implements PositionDailySyncUseCase {

    private static final String CODE_PREFIX = "P";
    private static final int CODE_DIGITS = 6;

    private final IamUserQueryPort iamUserQueryPort;
    private final PositionQueryPort positionQueryPort;
    private final PositionCommandPort positionCommandPort;

    @Override
    @Transactional
    public void execute() {
        LocalDateTime now = AppClock.nowDateTime();
        int nextSequence = nextSequence();
        int insertedCount = 0;

        for (NamePairDto item : iamUserQueryPort.findLatestJobTitleNamePairs()) {
            String name = trimToNull(item.name());
            if (name == null || positionQueryPort.findByName(name).isPresent()) {
                continue;
            }

            Position position = new Position();
            position.setCode(formatCode(nextSequence));
            position.setName(name);
            position.setNameEn(trimToNull(item.nameEn()));
            position.setSortOrder(nextSequence);
            position.setIsActive(true);
            position.setRegId(SystemConstant.SYSTEM_ID);
            position.setRegDtm(now);
            position.setUpdId(null);
            position.setUpdDtm(null);

            positionCommandPort.save(position);
            nextSequence++;
            insertedCount++;
        }

        log.info("[PositionDailySync] insertedCount={}", insertedCount);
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
