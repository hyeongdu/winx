package com.lge.winx.iam.persistence.port;

import com.lge.winx.iam.persistence.entity.IamUser;
import com.lge.winx.common.persistence.dto.NamePairDto;
import java.util.List;
import java.util.Optional;

public interface IamUserQueryPort {

    Optional<IamUser> findLatestBySsoId(String ssoId);

    List<NamePairDto> findLatestJobTitleNamePairs();

    List<IamUser> findByProcFlag(String procFlag);

    int updateProcFlagBySfUserIds(List<String> sfUserIds, String procFlag);
}
