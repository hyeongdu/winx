package com.lge.winx.biz.syslog.persistence.entity;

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
import org.hibernate.annotations.DynamicInsert;

/**
 * 시스템 로그 (system_log).
 */
@Entity
@Table(name = "system_log")
@Getter
@Setter
@NoArgsConstructor
@DynamicInsert
public class SystemLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "ip", length = 45)
    private String ip;

    @Column(name = "node_measure_id")
    private Long nodeMeasureId;

    @Column(name = "node_business_id")
    private Long nodeBusinessId;

    @Column(name = "system_log_action_type_code", length = 50)
    private String systemLogActionTypeCode;

    @Column(name = "system_log_menu_type_code", length = 50)
    private String systemLogMenuTypeCode;

    @Column(name = "log_detail", length = 500)
    private String logDetail;

    @Column(name = "log_detail_en", length = 500)
    private String logDetailEn;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;
}
