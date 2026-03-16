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
@Table(name = "user_business")
@Getter
@Setter
@NoArgsConstructor
public class UserBusiness {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "node_business_id", nullable = false)
    private Long nodeBusinessId;

    @Column(name = "role_code", length = 50)
    private String roleCode;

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

    private UserBusiness(Long userId, Long nodeBusinessId, String roleCode, String regId, LocalDateTime regDtm) {
        this.userId = userId;
        this.nodeBusinessId = nodeBusinessId;
        this.roleCode = roleCode;
        this.isActive = true;
        this.regId = regId;
        this.regDtm = regDtm;
    }

    public static UserBusiness create(Long userId, Long nodeBusinessId, String roleCode,
            String regId, LocalDateTime regDtm) {
        return new UserBusiness(userId, nodeBusinessId, roleCode, regId, regDtm);
    }
}
