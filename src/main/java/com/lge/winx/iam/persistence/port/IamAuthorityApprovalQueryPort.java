package com.lge.winx.iam.persistence.port;

import com.lge.winx.iam.persistence.entity.IamAuthorityApproval;
import java.util.List;

public interface IamAuthorityApprovalQueryPort {

    List<IamAuthorityApproval> findAllByApigwTransferFlagN();
}
