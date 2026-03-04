package com.lge.winx.biz.freezing.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "freezing_potential")
@Getter
@Setter
public class FreezingPotential {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "node_business_id", nullable = false)
    private Long nodeBusinessId;

    @Column(name = "year", nullable = false)
    private Integer year;

    @Column(name = "month", nullable = false)
    private Integer month;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = false;

    @Column(name = "reg_id", length = 255, nullable = false, updatable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false, updatable = false)
    private LocalDateTime regDtm;

}
