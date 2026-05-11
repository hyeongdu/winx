package com.lge.winx.account.user.persistence.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "`system_user`",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_system_user_code", columnNames = "user_code")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "user_code", length = 100, nullable = false)
    private String userCode;

    @Column(name = "employee_number", length = 30)
    private String employeeNumber;

    @Column(name = "name", length = 100)
    private String name;

    @Column(name = "email", length = 100)
    private String email;

    @Column(name = "secondary_email", length = 100)
    private String secondaryEmail;

    @Column(name = "department_code", length = 10)
    private String departmentCode;

    @Column(name = "legal_entity_code", length = 50)
    private String legalEntityCode;

    @Column(name = "position_code", length = 50)
    private String positionCode;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;

}
