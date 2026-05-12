package com.lge.winx.iam.persistence.port;

import com.lge.winx.iam.persistence.entity.IamAuthorityApproval;

public interface IamAuthorityApprovalCommandPort {

    IamAuthorityApproval save(IamAuthorityApproval entity);
}
