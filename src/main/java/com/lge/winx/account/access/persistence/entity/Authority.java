package com.lge.winx.account.access.persistence.entity;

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
@Table(name = "`AUTHORITY`")
@Getter
@Setter
@NoArgsConstructor
public class Authority {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IF_RESPONSIBILITY_ID", nullable = false)
    private Integer ifResponsibilityId;

    @Column(name = "SYSTEM_CODE", length = 30, nullable = false)
    private String systemCode;

    @Column(name = "RESPONSIBILITY_CODE", length = 30, nullable = false)
    private String responsibilityCode;

    @Column(name = "RESPONSIBILITY_OPTION_CODE", length = 30, nullable = false)
    private String responsibilityOptionCode;

    @Column(name = "ROLE_CODE", length = 50, nullable = false)
    private String roleCode;

    @Column(name = "RESPONSIBILITY_NAME", length = 300)
    private String responsibilityName;

    @Column(name = "RESPONSIBILITY_ENG_NAME", length = 300)
    private String responsibilityEngName;

    @Column(name = "RESP_AFFILIATE_MNG_FLAG", length = 1, nullable = false)
    private String respAffiliateMngFlag;

    @Column(name = "DOMAIN_CODE", length = 30)
    private String domainCode;

    @Column(name = "MODULE_CODE", length = 30)
    private String moduleCode;

    @Column(name = "DIVISION_CODE", length = 20)
    private String divisionCode;

    @Column(name = "INQUIRY_AUTHORITY_FLAG", length = 1)
    private String inquiryAuthorityFlag;

    @Column(name = "SOD_EXCEPTION_FLAG", length = 1)
    private String sodExceptionFlag;

    @Column(name = "RESPONSIBILITY_DESC", length = 1000)
    private String responsibilityDesc;

    @Column(name = "REMARKS", length = 2000)
    private String remarks;

    @Column(name = "USE_FLAG", length = 1)
    private String useFlag;

    @Column(name = "EFFECTIVE_START_YYYYMMDD", length = 8)
    private String effectiveStartYyyymmdd;

    @Column(name = "EFFECTIVE_END_YYYYMMDD", length = 8)
    private String effectiveEndYyyymmdd;

    @Column(name = "TOP_MENU_ID")
    private Integer topMenuId;

    @Column(name = "TOP_MENU_NAME", length = 300)
    private String topMenuName;

    @Column(name = "APPLICATION_SHORT_NAME", length = 30)
    private String applicationShortName;

    @Column(name = "APPLICATION_NAME", length = 100)
    private String applicationName;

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
    private Integer transmissionId;

    @Column(name = "TRANSMISSION_COUNT")
    private Integer transmissionCount;

    @Column(name = "TRANSFER_FLAG", length = 1, nullable = false)
    private String transferFlag;

    @Column(name = "TRANSFER_DATE")
    private LocalDateTime transferDate;

    @Column(name = "GLOBAL_UNIQUE_ID", length = 100)
    private String globalUniqueId;

    @Column(name = "BAM_SEQUENCE_ID")
    private Integer bamSequenceId;

    @Column(name = "OLD_GLOBAL_UNIQUE_ID", length = 100)
    private String oldGlobalUniqueId;

    @Column(name = "APIGW_TRANSFER_FLAG", length = 1, nullable = false)
    private String apigwTransferFlag;

    @Column(name = "APIGW_TRANSFER_DATE")
    private LocalDateTime apigwTransferDate;
}
