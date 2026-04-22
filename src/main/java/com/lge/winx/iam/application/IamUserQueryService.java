package com.lge.winx.iam.application;

import com.lge.winx.iam.application.port.IamUserQueryUseCase;
import com.lge.winx.iam.persistence.entity.IamUser;
import com.lge.winx.iam.persistence.port.IamUserQueryPort;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class IamUserQueryService implements IamUserQueryUseCase {

    private final IamUserQueryPort iamUserQueryPort;

    @Override
    public Optional<IamUser> findLatestBySsoId(String ssoId) {
        return iamUserQueryPort.findLatestBySsoId(ssoId);
    }

    @Override
    public List<IamUser> findByProcFlag(String procFlag) {
        return iamUserQueryPort.findByProcFlag(procFlag);
    }

    @Override
    @Transactional
    public int updateProcFlagBySfUserIds(List<String> sfUserIds, String procFlag) {
        return iamUserQueryPort.updateProcFlagBySfUserIds(sfUserIds, procFlag);
    }
}
