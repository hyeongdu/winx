package com.lge.winx.biz.alarm.persistence.entity;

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
@Table(name = "alarm")
@Getter
@Setter
@NoArgsConstructor
public class Alarm {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "node_business_id", nullable = false)
    private Long nodeBusinessId;

    @Column(name = "alarm_action_code", length = 50, nullable = false)
    private String alarmActionCode;

    @Column(name = "receiver_id", length = 100, nullable = false)
    private String receiverId;

    @Column(name = "title", length = 255, nullable = false)
    private String title;

    @Column(name = "title_en", length = 255)
    private String titleEn;

    @Column(name = "message", columnDefinition = "TEXT", nullable = false)
    private String message;

    @Column(name = "message_en", columnDefinition = "TEXT")
    private String messageEn;

    @Column(name = "node_measure_id")
    private Long nodeMeasureId;

    @Column(name = "is_read", nullable = false)
    private Boolean isRead;

    @Column(name = "read_dtm")
    private LocalDateTime readDtm;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "reg_id", length = 100, nullable = false)
    private String regId;
}
