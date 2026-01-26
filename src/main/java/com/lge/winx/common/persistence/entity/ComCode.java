package com.lge.winx.common.persistence.entity;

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
@Table(name = "com_code")
@IdClass(ComCodeId.class)
@Getter
@Setter
@NoArgsConstructor
public class ComCode {

    @Id
    @Column(name = "group_code", length = 50)
    private String groupCode;

    @Id
    @Column(name = "code", length = 50)
    private String code;

    @Column(name = "name", length = 200)
    private String name;

    @Column(name = "name_en", length = 200)
    private String nameEn;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
