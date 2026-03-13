package com.lge.winx.account.bookmark.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "bookmark", uniqueConstraints = {
        @UniqueConstraint(name = "uk_user_node_menu", columnNames = {"user_id", "node_business_id", "menu_code"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class V2BookmarkEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, length = 255)
    private String userId;

    @Column(name = "node_business_id", nullable = false)
    private Long nodeBusinessId;

    @Column(name = "menu_code", nullable = false, length = 255)
    private String menuCode;

    @Column(name = "reg_id", nullable = false, length = 255)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    public V2BookmarkEntity(String userId, Long businessId, String menuCode) {
        this.menuCode = menuCode;
        this.userId = userId;
        this.nodeBusinessId = businessId;
        this.regId = userId;
        this.regDtm = LocalDateTime.now();
    }
}
