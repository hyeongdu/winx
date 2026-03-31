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
@Table(name = "`IAM_USER`")
@Getter
@Setter
@NoArgsConstructor
public class IamUser {

    @Id
    @Column(name = "SF_USER_ID", length = 30, nullable = false)
    private String sfUserId;

    @Column(name = "SF_PERSON_ID", length = 30)
    private String sfPersonId;

    @Column(name = "EMPLOYEE_NUMBER", length = 30)
    private String employeeNumber;

    @Column(name = "NAME", length = 100)
    private String name;

    @Column(name = "NAME_ENG", length = 100)
    private String nameEng;

    @Column(name = "FIRST_NAME", length = 100)
    private String firstName;

    @Column(name = "MIDDLE_NAME", length = 100)
    private String middleName;

    @Column(name = "LAST_NAME", length = 100)
    private String lastName;

    @Column(name = "EMAIL", length = 100)
    private String email;

    @Column(name = "HTGUBUN", length = 30)
    private String htgubun;

    @Column(name = "BUSINESS_AREA", length = 30)
    private String businessArea;

    @Column(name = "ORGANIZATION_ID", length = 22)
    private String organizationId;

    @Column(name = "SUPERVISOR_NUMBER", length = 30)
    private String supervisorNumber;

    @Column(name = "JOB_TITLE_CD", length = 30)
    private String jobTitleCd;

    @Column(name = "JOB_TITLE", length = 100)
    private String jobTitle;

    @Column(name = "JOB_TITLE_ENG", length = 220)
    private String jobTitleEng;

    @Column(name = "JOB_NAME", length = 300)
    private String jobName;

    @Column(name = "GRADE_NAME", length = 100)
    private String gradeName;

    @Column(name = "POSITION_CD", length = 30)
    private String positionCd;

    @Column(name = "POSITION_NAME", length = 100)
    private String positionName;

    @Column(name = "EMPLOYEE_CATEGORY", length = 100)
    private String employeeCategory;

    @Column(name = "LOCATION_ID", length = 30)
    private String locationId;

    @Column(name = "LOCATION_NAME", length = 100)
    private String locationName;

    @Column(name = "FSE_YN", length = 1)
    private String fseYn;

    @Column(name = "EQUAL_EMPLOYEE_NUMBER", length = 100)
    private String equalEmployeeNumber;

    @Column(name = "HIRE_DATE", length = 8)
    private String hireDate;

    @Column(name = "RESIGNATION_DATE", length = 8)
    private String resignationDate;

    @Column(name = "RETIRE_EXPECT_DATE", length = 8)
    private String retireExpectDate;

    @Column(name = "RETIRE_REQUESTED_DATE", length = 8)
    private String retireRequestedDate;

    @Column(name = "DISPLAY_TITLE_KR", length = 50)
    private String displayTitleKr;

    @Column(name = "DISPLAY_TITLE_EN", length = 50)
    private String displayTitleEn;

    @Column(name = "COST_ORG_ID", length = 10)
    private String costOrgId;

    @Column(name = "COST_CENTER", length = 10)
    private String costCenter;

    @Column(name = "OFFC_TEL_NO", length = 50)
    private String offcTelNo;

    @Column(name = "SSO_ID", length = 30)
    private String ssoId;

    @Column(name = "EXTERNAL_MAIL", length = 240)
    private String externalMail;

    @Column(name = "AD_EMP_GUBUN", length = 1)
    private String adEmpGubun;

    @Column(name = "MANAGEMENT_ORGAN", length = 15)
    private String managementOrgan;

    @Column(name = "MANAGEMENT_ORGAN_NAME", length = 150)
    private String managementOrganName;

    @Column(name = "FAX_TEL", length = 60)
    private String faxTel;

    @Column(name = "PROC_FLAG", length = 1)
    private String procFlag;

    @Column(name = "CUD_KEY", length = 1)
    private String cudKey;

    @Column(name = "APIGW_TRANSFER_FLAG", length = 1)
    private String apigwTransferFlag;

    @Column(name = "APIGW_TRANSFER_DATE")
    private LocalDateTime apigwTransferDate;

    @Column(name = "APIGW_ERRORMSG", length = 4000)
    private String apigwErrormsg;
}
