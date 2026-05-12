package com.lge.winx.iam.persistence.repository;

import com.lge.winx.iam.persistence.entity.IamAuthorityApproval;
import com.lge.winx.iam.persistence.entity.IamAuthorityApprovalId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IamAuthorityApprovalJpaRepository extends JpaRepository<IamAuthorityApproval, IamAuthorityApprovalId> {

    List<IamAuthorityApproval> findAllByApigwTransferFlag(String apigwTransferFlag);
}
