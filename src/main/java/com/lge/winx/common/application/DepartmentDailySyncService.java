package com.lge.winx.common.application;

import com.lge.winx.common.application.port.DepartmentDailySyncUseCase;
import com.lge.winx.common.constants.SystemConstant;
import com.lge.winx.common.persistence.dto.NamePairDto;
import com.lge.winx.common.persistence.entity.Department;
import com.lge.winx.common.persistence.port.DepartmentCommandPort;
import com.lge.winx.common.persistence.port.DepartmentQueryPort;
import com.lge.winx.common.persistence.port.IamOrganizationQueryPort;
import com.lge.winx.shared.AppClock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class DepartmentDailySyncService implements DepartmentDailySyncUseCase {

    private static final String CODE_PREFIX = "D";
    private static final int CODE_DIGITS = 6;

    private final IamOrganizationQueryPort iamOrganizationQueryPort;
    private final DepartmentQueryPort departmentQueryPort;
    private final DepartmentCommandPort departmentCommandPort;

    @Override
    @Transactional
    public void execute() {
        LocalDateTime now = AppClock.nowDateTime();
        int nextSequence = nextSequence();
        int insertedCount = 0;

        for (NamePairDto item : iamOrganizationQueryPort.findLatestDepartmentNamePairs()) {
            String name = trimToNull(item.name());
            if (name == null || departmentQueryPort.findByName(name).isPresent()) {
                continue;
            }

            Department department = new Department();
            department.setCode(formatCode(nextSequence));
            department.setName(name);
            department.setNameEn(trimToNull(item.nameEn()));
            department.setSortOrder(nextSequence);
            department.setIsActive(true);
            department.setRegId(SystemConstant.SYSTEM_ID);
            department.setRegDtm(now);
            department.setUpdId(null);
            department.setUpdDtm(null);

            departmentCommandPort.save(department);
            nextSequence++;
            insertedCount++;
        }

        log.info("[DepartmentDailySync] insertedCount={}", insertedCount);
    }

    private int nextSequence() {
        return departmentQueryPort.findTopByCodePrefix(CODE_PREFIX)
                .map(department -> parseNumericSuffix(department.getCode()) + 1)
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
