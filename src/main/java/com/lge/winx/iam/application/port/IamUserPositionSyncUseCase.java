package com.lge.winx.iam.application.port;

import com.lge.winx.iam.persistence.entity.IamUser;
import java.util.List;

public interface IamUserPositionSyncUseCase {

    void execute(List<IamUser> targetUsers);
}
