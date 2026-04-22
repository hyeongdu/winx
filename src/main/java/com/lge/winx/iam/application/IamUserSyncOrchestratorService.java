package com.lge.winx.iam.application;

import com.lge.winx.iam.application.port.IamUserDepartmentSyncUseCase;
import com.lge.winx.iam.application.port.IamUserLegalEntitySyncUseCase;
import com.lge.winx.iam.application.port.IamUserPositionSyncUseCase;
import com.lge.winx.iam.application.port.IamUserSyncOrchestratorUseCase;
import com.lge.winx.iam.application.port.IamUserQueryUseCase;
import com.lge.winx.iam.application.port.IamUserSystemUserSyncUseCase;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import com.lge.winx.iam.persistence.entity.IamUser;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class IamUserSyncOrchestratorService implements IamUserSyncOrchestratorUseCase {

    private final IamUserQueryUseCase iamUserQueryUseCase;
    private final IamUserPositionSyncUseCase iamUserPositionSyncUseCase;
    private final IamUserLegalEntitySyncUseCase iamUserLegalEntitySyncUseCase;
    private final IamUserDepartmentSyncUseCase iamUserDepartmentSyncUseCase;
    private final IamUserSystemUserSyncUseCase iamUserSystemUserSyncUseCase;

    @Override
    @Transactional
    public void execute() {
        // IAM_USER에서 아직 처리되지 않은(PROC_FLAG=N) 대상만 배치 처리한다.
        List<IamUser> pendingUsers = iamUserQueryUseCase.findByProcFlag("N");
        if (pendingUsers.isEmpty()) {
            return;
        }
        // 동일 사번 히스토리가 누적된 경우 APIGW_TRANSFER_DATE 최신건만 처리 대상으로 사용한다.
        List<IamUser> targetUsers = selectLatestUsersForProcessing(pendingUsers);

        // 1) IAM_USER.JOB_TITLE 기준으로 position 공통코드를 동기화한다.
        iamUserPositionSyncUseCase.execute(targetUsers);
        // 2) IAM_ORGANIZATION.SUBSIDIARY 기준으로 legal entity 공통코드를 동기화한다.
        iamUserLegalEntitySyncUseCase.execute(targetUsers);
        // 3) IAM_ORGANIZATION.ORGANIZATION_NAME 기준으로 department 공통코드를 동기화한다.
        iamUserDepartmentSyncUseCase.execute(targetUsers);
        // 4) 사번 기준 system_user를 찾아 조직코드 변경 및 sso_id 변경 연계(system_user_authority/LGUser/USER_AUTHORITY)를 반영한다.
        iamUserSystemUserSyncUseCase.execute(targetUsers);

        // 처리 대상 선정과 무관하게, 이번 배치에 잡힌 PROC_FLAG=N row는 모두 Y로 마감 처리한다.
        int updatedCount = iamUserQueryUseCase.updateProcFlagBySfUserIds(
                pendingUsers.stream().map(IamUser::getSfUserId).toList(),
                "Y"
        );
        log.info("[IamUserSync] pendingCount={}, processedLatestCount={}, procFlagUpdatedCount={}",
                pendingUsers.size(), targetUsers.size(), updatedCount);
    }

    private List<IamUser> selectLatestUsersForProcessing(List<IamUser> pendingUsers) {
        Map<String, IamUser> latestByKey = new LinkedHashMap<>();
        for (IamUser iamUser : pendingUsers) {
            String employeeNo = trimToNull(iamUser.getEmployeeNumber());
            String key = employeeNo != null ? "EMP:" + employeeNo : "SF:" + iamUser.getSfUserId();
            IamUser previous = latestByKey.get(key);
            if (previous == null || isNewer(iamUser, previous)) {
                latestByKey.put(key, iamUser);
            }
        }
        return latestByKey.values().stream().toList();
    }

    private boolean isNewer(IamUser candidate, IamUser current) {
        LocalDateTime candidateDate = candidate.getApigwTransferDate();
        LocalDateTime currentDate = current.getApigwTransferDate();
        if (candidateDate == null && currentDate != null) {
            return false;
        }
        if (candidateDate != null && currentDate == null) {
            return true;
        }
        if (candidateDate != null && currentDate != null) {
            int compare = candidateDate.compareTo(currentDate);
            if (compare != 0) {
                return compare > 0;
            }
        }
        String candidateSfUserId = trimToNull(candidate.getSfUserId());
        String currentSfUserId = trimToNull(current.getSfUserId());
        if (candidateSfUserId == null) {
            return false;
        }
        if (currentSfUserId == null) {
            return true;
        }
        return candidateSfUserId.compareTo(currentSfUserId) > 0;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
