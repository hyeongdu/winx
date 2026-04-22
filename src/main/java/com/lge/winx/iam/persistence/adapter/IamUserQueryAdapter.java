package com.lge.winx.iam.persistence.adapter;

import com.lge.winx.iam.persistence.entity.IamUser;
import com.lge.winx.common.persistence.dto.NamePairDto;
import com.lge.winx.iam.persistence.port.IamUserQueryPort;
import com.lge.winx.iam.persistence.repository.IamUserJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class IamUserQueryAdapter implements IamUserQueryPort {

    private final IamUserJpaRepository iamUserJpaRepository;

    @Override
    public Optional<IamUser> findLatestBySsoId(String ssoId) {
        if (ssoId == null || ssoId.isBlank()) {
            return Optional.empty();
        }
        return iamUserJpaRepository.findFirstBySsoIdOrderByApigwTransferDateDescSfUserIdDesc(ssoId.trim());
    }

    @Override
    public List<NamePairDto> findLatestJobTitleNamePairs() {
        return iamUserJpaRepository.findLatestJobTitleNamePairs().stream()
                .map(item -> new NamePairDto(item.getName(), item.getNameEn()))
                .toList();
    }

    @Override
    public List<IamUser> findByProcFlag(String procFlag) {
        if (procFlag == null || procFlag.isBlank()) {
            return List.of();
        }
        return iamUserJpaRepository.findByProcFlag(procFlag.trim());
    }

    @Override
    public int updateProcFlagBySfUserIds(List<String> sfUserIds, String procFlag) {
        if (sfUserIds == null || sfUserIds.isEmpty() || procFlag == null || procFlag.isBlank()) {
            return 0;
        }
        return iamUserJpaRepository.updateProcFlagBySfUserIds(sfUserIds, procFlag.trim());
    }
}
