package com.lge.winx.iam.persistence.adapter;

import com.lge.winx.iam.persistence.entity.IamAuthorityApproval;
import com.lge.winx.iam.persistence.port.IamAuthorityApprovalCommandPort;
import com.lge.winx.iam.persistence.port.IamAuthorityApprovalQueryPort;
import com.lge.winx.iam.persistence.repository.IamAuthorityApprovalJpaRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class IamAuthorityApprovalAdapter implements IamAuthorityApprovalQueryPort, IamAuthorityApprovalCommandPort {

    private final IamAuthorityApprovalJpaRepository repository;

    @Override
    public List<IamAuthorityApproval> findAllByApigwTransferFlagN() {
        return repository.findAllByApigwTransferFlag("N");
    }

    @Override
    public IamAuthorityApproval save(IamAuthorityApproval entity) {
        return repository.save(entity);
    }
}
