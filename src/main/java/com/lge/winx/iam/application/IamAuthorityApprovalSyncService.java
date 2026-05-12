package com.lge.winx.iam.application;

import com.lge.winx.iam.application.port.IamAuthorityApprovalSyncUseCase;
import com.lge.winx.iam.persistence.entity.IamAuthorityApproval;
import com.lge.winx.iam.persistence.port.IamAuthorityApprovalCommandPort;
import com.lge.winx.iam.persistence.port.IamAuthorityApprovalQueryPort;
import com.lge.winx.shared.AppClock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class IamAuthorityApprovalSyncService implements IamAuthorityApprovalSyncUseCase {

    private final IamAuthorityApprovalQueryPort queryPort;
    private final IamAuthorityApprovalCommandPort commandPort;
    private final List<IamAuthorityApprovalProcessor> processors;

    @Override
    public void execute() {
        List<IamAuthorityApproval> targets = queryPort.findAllByApigwTransferFlagN();
        log.info("[IamAuthorityApprovalSync] start. targets={}", targets.size());

        for (IamAuthorityApproval approval : targets) {
            processOne(approval);
        }

        log.info("[IamAuthorityApprovalSync] done.");
    }

    // 각 레코드는 독립적으로 처리한다.
    // processor.process()가 @Transactional이므로 건별 트랜잭션이 보장되며,
    // 한 건 실패가 다른 건에 영향을 주지 않는다.
    private void processOne(IamAuthorityApproval approval) {
        try {
            IamAuthorityApprovalProcessor processor = processors.stream()
                    .filter(p -> p.supports(approval.getRespReqTypeCd()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "지원하지 않는 타입: " + approval.getRespReqTypeCd()));

            processor.process(approval);
            markSuccess(approval);
        } catch (Exception e) {
            log.error("[IamAuthorityApprovalSync] failed. arRespReqId={}, arRespReqDtlId={}, type={}, message={}",
                    approval.getArRespReqId(), approval.getArRespReqDtlId(),
                    approval.getRespReqTypeCd(), e.getMessage(), e);
            markFailure(approval, e);
        }
    }

    private void markSuccess(IamAuthorityApproval approval) {
        approval.setApigwTransferFlag("Y");
        approval.setApigwTransferDate(AppClock.nowDateTime());
        approval.setApigwErrormsg(null);
        commandPort.save(approval);
    }

    private void markFailure(IamAuthorityApproval approval, Exception e) {
        String message = e.getMessage();
        if (message != null && message.length() > 4000) {
            message = message.substring(0, 4000);
        }
        approval.setApigwErrormsg(message);
        commandPort.save(approval);
    }
}
