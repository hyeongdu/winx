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
    private Long id;

    @Column(name = "name", length = 100)
    private String name;

    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "company_code", length = 50)
    private String companyCode;

    @Column(name = "department_code", length = 50)
    private String departmentCode;

    @Column(name = "position_code", length = 50)
    private String positionCode;

    @Column(name = "user_status_code", length = 50)
    private String userStatusCode;

    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "is_admin")
    private Boolean isAdmin;

    @Column(name = "inactive_id", length = 255)
    private String inactiveId;

    @Column(name = "inactive_dtm")
    private LocalDateTime inactiveDtm;

    @Column(name = "last_login_dtm")
    private LocalDateTime lastLoginDtm;

    @Column(name = "remark", length = 500)
    private String remark;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
