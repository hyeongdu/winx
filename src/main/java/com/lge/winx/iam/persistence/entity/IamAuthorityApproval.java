package com.lge.winx.iam.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "`IAM_AUTHORITY_APPROVAL`")
@IdClass(IamAuthorityApprovalId.class)
@Getter
@Setter
@NoArgsConstructor
public class IamAuthorityApproval {

    @Id
    @Column(name = "SYS_ID", nullable = false)
    private Integer sysId;

    @Id
    @Column(name = "AR_RESP_REQ_ID", nullable = false)
    private Integer arRespReqId;

    @Id
    @Column(name = "AR_RESP_REQ_DTL_ID", nullable = false)
    private Integer arRespReqDtlId;

    @Id
    @Column(name = "SYS_CD", length = 30, nullable = false)
    private String sysCd;

    @Column(name = "EMP_NO", length = 30, nullable = false)
    private String empNo;

    @Column(name = "AC_USER_ID")
    private Integer acUserId;

    @Column(name = "AC_USER_AFF_CD", length = 30)
    private String acUserAffCd;

    @Column(name = "SSO_ID", length = 100)
    private String ssoId;

    @Column(name = "MAIL_ADDR", length = 240)
    private String mailAddr;

    @Column(name = "JOB_STAT_CD", length = 30)
    private String jobStatCd;

    @Column(name = "AC_RESP_ID")
    private Integer acRespId;

    @Column(name = "REF_RESP_CD", length = 300)
    private String refRespCd;

    @Column(name = "REF_RESP_OPT_CD", length = 30)
    private String refRespOptCd;

    @Column(name = "RESP_TYPE", length = 150)
    private String respType;

    @Column(name = "RESP_NAME", length = 240)
    private String respName;

    @Column(name = "RESP_DSPL_NAME", length = 150)
    private String respDsplName;

    @Column(name = "RESP_DESC", length = 1000)
    private String respDesc;

    @Column(name = "RESP_REQ_TYPE_CD", length = 75)
    private String respReqTypeCd;

    @Column(name = "APPLY_TYPE", length = 30)
    private String applyType;

    @Column(name = "APPLY_TYPE_DESC", length = 300)
    private String applyTypeDesc;

    @Column(name = "DOMAIN_CD", length = 30)
    private String domainCd;

    @Column(name = "MODULE_CD", length = 30)
    private String moduleCd;

    @Column(name = "VLD_START_YYYYMMDD", length = 8)
    private String vldStartYyyymmdd;

    @Column(name = "VLD_END_YYYYMMDD", length = 8)
    private String vldEndYyyymmdd;

    @Column(name = "ATTRIBUTE1", length = 300)
    private String attribute1;

    @Column(name = "ATTRIBUTE2", length = 300)
    private String attribute2;

    @Column(name = "ATTRIBUTE3", length = 300)
    private String attribute3;

    @Column(name = "ATTRIBUTE4", length = 300)
    private String attribute4;

    @Column(name = "ATTRIBUTE5", length = 300)
    private String attribute5;

    @Column(name = "ATTRIBUTE6", length = 300)
    private String attribute6;

    @Column(name = "ATTRIBUTE7", length = 300)
    private String attribute7;

    @Column(name = "ATTRIBUTE8", length = 300)
    private String attribute8;

    @Column(name = "ATTRIBUTE9", length = 300)
    private String attribute9;

    @Column(name = "ATTRIBUTE10", length = 300)
    private String attribute10;

    @Column(name = "ATTRIBUTE11", length = 300)
    private String attribute11;

    @Column(name = "ATTRIBUTE12", length = 300)
    private String attribute12;

    @Column(name = "ATTRIBUTE13", length = 300)
    private String attribute13;

    @Column(name = "ATTRIBUTE14", length = 300)
    private String attribute14;

    @Column(name = "ATTRIBUTE15", length = 300)
    private String attribute15;

    @Column(name = "CREATION_DATE")
    private LocalDateTime creationDate;

    @Column(name = "CREATED_BY", length = 30)
    private String createdBy;

    @Column(name = "LAST_UPDATE_DATE")
    private LocalDateTime lastUpdateDate;

    @Column(name = "LAST_UPDATED_BY", length = 30)
    private String lastUpdatedBy;

    @Column(name = "APIGW_TRANSFER_FLAG", length = 1)
    private String apigwTransferFlag;

    @Column(name = "APIGW_TRANSFER_DATE")
    private LocalDateTime apigwTransferDate;

    @Column(name = "APIGW_ERRORMSG", length = 4000)
    private String apigwErrormsg;

    @Column(name = "POSTING_STATUS_CODE", length = 30)
    private String postingStatusCode;

    @Column(name = "POSTING_DATE")
    private LocalDateTime postingDate;

    @Column(name = "POSTING_ERROR_DESC", length = 1000)
    private String postingErrorDesc;
}
