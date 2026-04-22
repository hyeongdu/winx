package com.lge.winx.common.application;

import com.lge.winx.common.application.port.DepartmentSyncUseCase;
import com.lge.winx.common.persistence.entity.Department;
import com.lge.winx.common.persistence.port.DepartmentCommandPort;
import com.lge.winx.common.persistence.port.DepartmentQueryPort;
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
public class DepartmentSyncService implements DepartmentSyncUseCase {

    private static final String CODE_PREFIX = "D";
    private static final int CODE_DIGITS = 6;

    private final DepartmentQueryPort departmentQueryPort;
    private final DepartmentCommandPort departmentCommandPort;

    @Override
    @Transactional
    public Department sync(String name, String nameEn, String actorId) {
        // 이름 기준으로 department를 찾고, 있으면 최신 값으로 동기화하고 없으면 신규 생성한다.
        String normalizedName = trimToNull(name);
        if (normalizedName == null) {
            log.warn("===> [DepartmentSyncService] department name is blank.");
            throw new CustomApiException(BaseErrorCode.USER_INFORMATION_DEPARTMENT_MAPPING_NOT_FOUND);
        }

        LocalDateTime now = AppClock.nowDateTime();
        Department department = departmentQueryPort.findByName(normalizedName).orElseGet(Department::new);
        boolean isNew = department.getCode() == null;

        if (isNew) {
            int next = nextSequence();
            department.setCode(formatCode(next));
            department.setSortOrder(next);
            department.setRegId(actorId);
            department.setRegDtm(now);
            department.setUpdId(null);
            department.setUpdDtm(null);
            log.info("===> [DepartmentSyncService] create department. code={}, name={}",
                    department.getCode(), normalizedName);
        } else {
            if (department.getSortOrder() == null) {
                department.setSortOrder(parseNumericSuffix(department.getCode()));
            }
            department.setUpdId(actorId);
            department.setUpdDtm(now);
            log.info("===> [DepartmentSyncService] sync department. code={}, name={}",
                    department.getCode(), normalizedName);
        }

        department.setName(normalizedName);
        department.setNameEn(trimToNull(nameEn));
        department.setIsActive(true);
        return departmentCommandPort.save(department);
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
