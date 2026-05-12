package com.lge.winx.iam.application;

import com.lge.winx.iam.persistence.entity.IamAuthorityApproval;

public interface IamAuthorityApprovalProcessor {

    boolean supports(String respReqTypeCd);

    void process(IamAuthorityApproval approval);
}
