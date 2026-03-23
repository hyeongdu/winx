package com.lge.winx.account.user.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "user")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long ifUserId;

    @Column(name = "SYSTEM_CODE", length = 30, nullable = false)
    private String systemCode;

    @Column(name = "USER_CODE", length = 100, nullable = false)
    private String userCode;


    @Column(name = "AFFILIATE_CODE", length = 4)
    private String affiliateCode;

    @Column(name = "CORPORATION_CODE", length = 8)
    private String corporationCode;

    @Column(name = "SSO_USER_ID", length = 40, nullable = false)
    private String ssoUserId;
    
    @Column(name = "USER_NAME", length = 100)
    private String userName;

    @Column(name = "MAIL_ADDR", length = 100)
    private String mailAddr;

    @Column(name = "EMPLOYEE_NO", length = 30, nullable = false)
    private String employeeNo;

    @Column(name = "KOR_EMPLOYEE_NO", length = 30)
    private String korEmployeeNo;

    @Column(name = "EMPLOYEE_ENG_NAME", length = 300)
    private String employeeEngName;

    @Column(name = "DIVISION_CODE", length = 3)
    private String divisionCode;

    @Column(name = "ORGANIZATION_ID")
    private Long organizationId;

    @Column(name = "DEPARTMENT_CODE", length = 10)
    private String departmentCode;

    @Column(name = "DEPARTMENT_NAME", length = 100)
    private String departmentName;

    @Column(name = "position_code", length = 50)
    private String positionCode; // TODO

    @Column(name = "LEGAL_ENTITY_CODE", length = 50)
    private String legalEntityCode;

    @Column(name = "JOB_NAME", length = 300)
    private String jobName;

    @Column(name = "POSITION_NAME", length = 300)
    private String positionName;

    @Column(name = "SOD_EXCEPTION_FLAG", length = 1)
    private String sodExceptionFlag;

    @Column(name = "SOD_EXCEPTION_REASON_DESC", length = 1000)
    private String sodExceptionReasonDesc;

    @Column(name = "EFFECTIVE_START_YYYYMMDD", length = 8)
    private String effectiveStartYyyymmdd;

    @Column(name = "EFFECTIVE_END_YYYYMMDD", length = 8)
    private String effectiveEndYyyymmdd;

    @Column(name = "REMARKS", length = 2000)
    private String remarks;

    @Column(name = "USE_FLAG", length = 1, nullable = false)
    private String useFlag;

    @Column(name = "GERP_USER_NAME", length = 100)
    private String gerpUserName;

    @Column(name = "ATTRIBUTE1", length = 150)
    private String attribute1;

    @Column(name = "ATTRIBUTE2", length = 150)
    private String attribute2;

    @Column(name = "ATTRIBUTE3", length = 150)
    private String attribute3;

    @Column(name = "ATTRIBUTE4", length = 150)
    private String attribute4;

    @Column(name = "ATTRIBUTE5", length = 150)
    private String attribute5;

    @Column(name = "ATTRIBUTE6", length = 150)
    private String attribute6;

    @Column(name = "ATTRIBUTE7", length = 150)
    private String attribute7;

    @Column(name = "ATTRIBUTE8", length = 150)
    private String attribute8;

    @Column(name = "ATTRIBUTE9", length = 150)
    private String attribute9;

    @Column(name = "ATTRIBUTE10", length = 150)
    private String attribute10;

    @Column(name = "ATTRIBUTE11", length = 150)
    private String attribute11;

    @Column(name = "ATTRIBUTE12", length = 150)
    private String attribute12;

    @Column(name = "ATTRIBUTE13", length = 150)
    private String attribute13;

    @Column(name = "ATTRIBUTE14", length = 150)
    private String attribute14;

    @Column(name = "ATTRIBUTE15", length = 150)
    private String attribute15;

    @Column(name = "CREATION_DATE", nullable = false)
    private LocalDateTime creationDate;

    @Column(name = "CREATED_BY_CODE", length = 30)
    private String createdByCode;

    @Column(name = "LAST_UPDATE_DATE", nullable = false)
    private LocalDateTime lastUpdateDate;

    @Column(name = "LAST_UPDATED_BY_CODE", length = 30)
    private String lastUpdatedByCode;

    @Column(name = "TRANSMISSION_ID")
    private Long transmissionId;

    @Column(name = "TRANSMISSION_COUNT")
    private Long transmissionCount;

    @Column(name = "TRANSFER_FLAG", length = 1, nullable = false)
    private String transferFlag;

    @Column(name = "TRANSFER_DATE")
    private LocalDateTime transferDate;

    @Column(name = "GLOBAL_UNIQUE_ID", length = 100)
    private String globalUniqueId;

    @Column(name = "BAM_SEQUENCE_ID")
    private Long bamSequenceId;

    @Column(name = "OLD_GLOBAL_UNIQUE_ID", length = 100)
    private String oldGlobalUniqueId;

    @Column(name = "APIGW_TRANSFER_FLAG", length = 1, nullable = false)
    private String apigwTransferFlag;

    @Column(name = "APIGW_TRANSFER_DATE")
    private LocalDateTime apigwTransferDate;

    private Boolean isAdmin; // TODO 삭제
}
