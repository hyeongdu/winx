package com.lge.winx.common.persistence.adapter;

import com.lge.winx.common.persistence.entity.IamUser;
import com.lge.winx.common.persistence.dto.NamePairDto;
import com.lge.winx.common.persistence.port.IamUserQueryPort;
import com.lge.winx.common.persistence.repository.IamUserJpaRepository;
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
}
