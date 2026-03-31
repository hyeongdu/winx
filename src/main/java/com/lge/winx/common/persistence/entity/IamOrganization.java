package com.lge.winx.common.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "`IAM_ORGANIZATION`")
@Getter
@Setter
@NoArgsConstructor
public class IamOrganization {

    @Id
    @Column(name = "ORGANIZATION_ID", length = 22, nullable = false)
    private String organizationId;

    @Column(name = "ORGANIZATION_NAME", length = 200)
    private String organizationName;

    @Column(name = "ORGANIZATION_NAME_ENG", length = 220)
    private String organizationNameEng;

    @Column(name = "DATE_FROM", length = 8)
    private String dateFrom;

    @Column(name = "COST_ORG_ID", length = 10)
    private String costOrgId;

    @Column(name = "COST_CENTER", length = 10)
    private String costCenter;

    @Column(name = "DATE_TO", length = 8)
    private String dateTo;

    @Column(name = "ORGANIZATION_MANAGER", length = 30)
    private String organizationManager;

    @Column(name = "ORGAN_LEVEL", length = 10)
    private String organLevel;

    @Column(name = "BUSINESS_AREA", length = 30)
    private String businessArea;

    @Column(name = "BIZ_PLACE_NAME", length = 200)
    private String bizPlaceName;

    @Column(name = "LOCATION_CD", length = 30)
    private String locationCd;

    @Column(name = "LOCATION", length = 200)
    private String location;

    @Column(name = "PARENT_ORGANIZATION_ID", length = 22)
    private String parentOrganizationId;

    @Column(name = "SUBSIDIARY", length = 200)
    private String subsidiary;

    @Column(name = "AFFILIATE_CODE", length = 10)
    private String affiliateCode;

    @Column(name = "ORG1_ID", length = 22)
    private String org1Id;

    @Column(name = "ORG1_NAME", length = 200)
    private String org1Name;

    @Column(name = "ORG2_ID", length = 22)
    private String org2Id;

    @Column(name = "ORG2_NAME", length = 200)
    private String org2Name;

    @Column(name = "OVERSEAS_ORGANIZATION_MANAGER", length = 30)
    private String overseasOrganizationManager;

    @Column(name = "SUBSIDIARY_OR_BRANCH", length = 30)
    private String subsidiaryOrBranch;

    @Column(name = "ORG_SORT", length = 100)
    private String orgSort;

    @Column(name = "APIGW_TRANSFER_FLAG", length = 1)
    private String apigwTransferFlag;

    @Column(name = "APIGW_TRANSFER_DATE")
    private LocalDateTime apigwTransferDate;

    @Column(name = "APIGW_ERRORMSG", length = 4000)
    private String apigwErrormsg;
}
