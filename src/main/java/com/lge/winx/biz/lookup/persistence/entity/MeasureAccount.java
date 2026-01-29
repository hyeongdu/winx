package com.lge.winx.biz.lookup.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "measure_account")
@Getter
@Setter
@NoArgsConstructor
public class MeasureAccount {

    @Id
    @Column(name = "code", length = 50, nullable = false)
    private String code;

    @Column(name = "level", nullable = false)
    private Integer level;

    @Column(name = "parent_code", length = 50)
    private String parentCode;

    @Column(name = "name", length = 200, nullable = false)
    private String name;

    @Column(name = "name_en", length = 200)
    private String nameEn;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Column(name = "is_total", nullable = false)
    private Boolean isTotal;

    @Column(name = "is_display", nullable = false)
    private Boolean isDisplay;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", insertable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
