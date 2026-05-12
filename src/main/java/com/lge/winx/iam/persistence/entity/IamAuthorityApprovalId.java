package com.lge.winx.iam.persistence.entity;

import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@NoArgsConstructor
@EqualsAndHashCode
public class IamAuthorityApprovalId implements Serializable {
    private Integer sysId;
    private Integer arRespReqId;
    private Integer arRespReqDtlId;
    private String sysCd;
}
