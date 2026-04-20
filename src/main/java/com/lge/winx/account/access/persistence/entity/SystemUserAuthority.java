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
@Table(name = "system_user_authority")
@Getter
@Setter
@NoArgsConstructor
public class SystemUserAuthority {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IF_USER_RESPONSIBILITY_ID", nullable = false)
    private Long ifUserResponsibilityId;

    @Column(name = "USER_CODE", length = 100, nullable = false)
    private String userCode;

    @Column(name = "EMPLOYEE_NUMBER", length = 30)
    private String employeeNumber;

    @Column(name = "RESPONSIBILITY_CODE", length = 30, nullable = false)
    private String responsibilityCode;

    @Column(name = "RESPONSIBILITY_OPTION_CODE", length = 30, nullable = false)
    private String responsibilityOptionCode;

    @Column(name = "USE_FLAG", length = 1)
    private String useFlag;

    @Column(name = "REMARKS", length = 2000)
    private String remarks;

    @Column(name = "CREATION_DATE", nullable = false)
    private LocalDateTime creationDate;

    @Column(name = "CREATED_BY_CODE", length = 30)
    private String createdByCode;

    @Column(name = "LAST_UPDATE_DATE", nullable = false)
    private LocalDateTime lastUpdateDate;

    @Column(name = "LAST_UPDATED_BY_CODE", length = 30)
    private String lastUpdatedByCode;


}
