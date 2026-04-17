package com.lge.winx.common.application;

import com.lge.winx.common.application.port.LegalEntityDailySyncUseCase;
import com.lge.winx.common.constants.SystemConstant;
import com.lge.winx.common.persistence.dto.NamePairDto;
import com.lge.winx.common.persistence.entity.LegalEntity;
import com.lge.winx.common.persistence.port.IamOrganizationQueryPort;
import com.lge.winx.common.persistence.port.LegalEntityCommandPort;
import com.lge.winx.common.persistence.port.LegalEntityQueryPort;
import com.lge.winx.shared.AppClock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LegalEntityDailySyncService implements LegalEntityDailySyncUseCase {

    private static final String CODE_PREFIX = "LE";
    private static final int CODE_DIGITS = 4;

    private final IamOrganizationQueryPort iamOrganizationQueryPort;
    private final LegalEntityQueryPort legalEntityQueryPort;
    private final LegalEntityCommandPort legalEntityCommandPort;

    @Override
    @Transactional
    public void execute() {
        LocalDateTime now = AppClock.nowDateTime();
        int nextSequence = nextSequence();
        int insertedCount = 0;

        for (NamePairDto item : iamOrganizationQueryPort.findLatestSubsidiaryNamePairs()) {
            String name = trimToNull(item.name());
            if (name == null || legalEntityQueryPort.findByName(name).isPresent()) {
                continue;
            }

            LegalEntity legalEntity = new LegalEntity();
            legalEntity.setCode(formatCode(nextSequence));
            legalEntity.setName(name);
            legalEntity.setNameEn(name);
            legalEntity.setSortOrder(nextSequence);
            legalEntity.setIsActive(true);
            legalEntity.setRegId(SystemConstant.SYSTEM_ID);
            legalEntity.setRegDtm(now);
            legalEntity.setUpdId(null);
            legalEntity.setUpdDtm(null);

            legalEntityCommandPort.save(legalEntity);
            nextSequence++;
            insertedCount++;
        }

        log.info("[LegalEntityDailySync] insertedCount={}", insertedCount);
    }

    private int nextSequence() {
        return legalEntityQueryPort.findTopByCodePrefix(CODE_PREFIX)
                .map(legalEntity -> parseNumericSuffix(legalEntity.getCode()) + 1)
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
