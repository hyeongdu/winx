package com.lge.winx.iam.application.port;

import com.lge.winx.iam.persistence.entity.IamUser;
import java.util.List;

public interface IamUserLegalEntitySyncUseCase {

    void execute(List<IamUser> targetUsers);
}
