package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.IamUser;
import com.lge.winx.common.persistence.dto.NamePairDto;
import java.util.List;
import java.util.Optional;

public interface IamUserQueryPort {

    Optional<IamUser> findLatestBySsoId(String ssoId);

    List<NamePairDto> findLatestJobTitleNamePairs();
}
