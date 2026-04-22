package com.lge.winx.iam.application;

import com.lge.winx.common.application.port.PositionSyncUseCase;
import com.lge.winx.common.constants.SystemConstant;
import com.lge.winx.iam.application.port.IamUserPositionSyncUseCase;
import com.lge.winx.iam.persistence.entity.IamUser;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class IamUserPositionSyncService implements IamUserPositionSyncUseCase {

    private final PositionSyncUseCase positionSyncUseCase;

    @Override
    @Transactional
    public void execute(List<IamUser> targetUsers) {
        // JOB_TITLE을 key로, 첫 유효 JOB_TITLE_ENG를 함께 보관해 동기화한다.
        Map<String, String> jobTitleNameEnMap = new LinkedHashMap<>();
        for (IamUser iamUser : targetUsers) {
            String title = trimToNull(iamUser.getJobTitle());
            if (title != null) {
                jobTitleNameEnMap.putIfAbsent(title, trimToNull(iamUser.getJobTitleEng()));
            }
        }
        for (Map.Entry<String, String> item : jobTitleNameEnMap.entrySet()) {
            positionSyncUseCase.sync(item.getKey(), item.getValue(), SystemConstant.SYSTEM_ID);
        }
        log.info("[IamUserPositionSync] syncedCount={}", jobTitleNameEnMap.size());
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
