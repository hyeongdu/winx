package com.lge.winx.common.application;

import com.lge.winx.common.application.port.LegalEntitySyncUseCase;
import com.lge.winx.common.persistence.entity.LegalEntity;
import com.lge.winx.common.persistence.port.LegalEntityCommandPort;
import com.lge.winx.common.persistence.port.LegalEntityQueryPort;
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
public class LegalEntitySyncService implements LegalEntitySyncUseCase {

    private static final String CODE_PREFIX = "LE";
    private static final int CODE_DIGITS = 4;

    private final LegalEntityQueryPort legalEntityQueryPort;
    private final LegalEntityCommandPort legalEntityCommandPort;

    @Override
    @Transactional
    public LegalEntity sync(String name, String actorId) {
        // 이름 기준으로 legal entity를 찾고, 있으면 최신 값으로 동기화하고 없으면 신규 생성한다.
        String normalizedName = trimToNull(name);
        if (normalizedName == null) {
            log.warn("===> [LegalEntitySyncService] legal entity name is blank.");
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_LEGAL_ENTITY_MAPPING_NOT_FOUND);
        }

        LocalDateTime now = AppClock.nowDateTime();
        LegalEntity legalEntity = legalEntityQueryPort.findByName(normalizedName).orElseGet(LegalEntity::new);
        boolean isNew = legalEntity.getCode() == null;

        if (isNew) {
            int next = nextSequence();
            legalEntity.setCode(formatCode(next));
            legalEntity.setSortOrder(next);
            legalEntity.setRegId(actorId);
            legalEntity.setRegDtm(now);
            legalEntity.setUpdId(null);
            legalEntity.setUpdDtm(null);
            log.info("===> [LegalEntitySyncService] create legal entity. code={}, name={}",
                    legalEntity.getCode(), normalizedName);
        } else {
            if (legalEntity.getSortOrder() == null) {
                legalEntity.setSortOrder(parseNumericSuffix(legalEntity.getCode()));
            }
            legalEntity.setUpdId(actorId);
            legalEntity.setUpdDtm(now);
            log.info("===> [LegalEntitySyncService] sync legal entity. code={}, name={}",
                    legalEntity.getCode(), normalizedName);
        }

        legalEntity.setName(normalizedName);
        legalEntity.setNameEn(normalizedName);
        legalEntity.setIsActive(true);
        return legalEntityCommandPort.save(legalEntity);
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
