package com.lge.winx.account.access.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "menu_role_permission")
@IdClass(MenuRolePermissionId.class)
@Getter
@Setter
@NoArgsConstructor
public class  MenuRolePermission {

    @Id
    @Column(name = "role_code", length = 50)
    private String roleCode;

    @Id
    @Column(name = "menu_code", length = 10)
    private String menuCode;

    @Column(name = "is_accessible")
    private Boolean isAccessible;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
