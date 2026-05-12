package com.lge.winx.iam.application.processor;

import com.lge.winx.iam.application.IamAuthorityApprovalProcessor;
import com.lge.winx.iam.persistence.entity.IamAuthorityApproval;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class UnchangedAuthorityApprovalProcessor implements IamAuthorityApprovalProcessor {

    @Override
    public boolean supports(String respReqTypeCd) {
        return "UNCHANGED".equals(respReqTypeCd);
    }

    @Override
    public void process(IamAuthorityApproval approval) {
        log.debug("[UnchangedAuthorityApprovalProcessor] skip. arRespReqId={}", approval.getArRespReqId());
    }
}
