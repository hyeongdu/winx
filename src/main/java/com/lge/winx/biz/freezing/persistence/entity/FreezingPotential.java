package com.lge.winx.biz.freezing.persistence.entity;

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
@Table(name = "freezing_potential")
@Getter
@Setter
@NoArgsConstructor
public class FreezingPotential {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "potential_year")
    private Integer potentialYear;

    @Column(name = "is_frozen_jan")
    private Boolean isFrozenJan;

    @Column(name = "is_frozen_feb")
    private Boolean isFrozenFeb;

    @Column(name = "is_frozen_mar")
    private Boolean isFrozenMar;

    @Column(name = "is_frozen_apr")
    private Boolean isFrozenApr;

    @Column(name = "is_frozen_may")
    private Boolean isFrozenMay;

    @Column(name = "is_frozen_jun")
    private Boolean isFrozenJun;

    @Column(name = "is_frozen_jul")
    private Boolean isFrozenJul;

    @Column(name = "is_frozen_aug")
    private Boolean isFrozenAug;

    @Column(name = "is_frozen_sep")
    private Boolean isFrozenSep;

    @Column(name = "is_frozen_oct")
    private Boolean isFrozenOct;

    @Column(name = "is_frozen_nov")
    private Boolean isFrozenNov;

    @Column(name = "is_frozen_dec")
    private Boolean isFrozenDec;

    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "start_date")
    private LocalDateTime startDate;

    @Column(name = "end_date")
    private LocalDateTime endDate;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
