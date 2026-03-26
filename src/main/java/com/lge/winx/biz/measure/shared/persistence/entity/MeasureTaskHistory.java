package com.lge.winx.biz.measure.shared.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "measure_task_history")
@Getter
@Setter
@NoArgsConstructor
public class MeasureTaskHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "measure_task_id")
    private Long measureTaskId;

    @Column(name = "node_measure_id")
    private Long nodeMeasureId;

    @Column(name = "action", length = 200)
    private String action;

    @Column(name = "task_status_code", length = 50)
    private String taskStatusCode;

    @Column(name = "plan_start_date")
    private LocalDate planStartDate;

    @Column(name = "plan_end_date")
    private LocalDate planEndDate;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "diff_end_day")
    private Integer diffEndDay;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "tracking_id")
    private Integer trackingId;

    @Column(name = "version")
    private Integer version;

    @Column(name = "is_changed")
    private Boolean isChanged;

    @Column(name = "is_changed_action")
    private Boolean isChangedAction;

    @Column(name = "is_changed_task_status_code")
    private Boolean isChangedTaskStatusCode;

    @Column(name = "is_changed_start_date")
    private Boolean isChangedStartDate;

    @Column(name = "is_changed_end_date")
    private Boolean isChangedEndDate;

    @Column(name = "is_changed_diff_end_day")
    private Boolean isChangedDiffEndDay;

    @Column(name = "is_changed_remarks")
    private Boolean isChangedRemarks;

    @Column(name = "is_changed_plan_start_date")
    private Boolean isChangedPlanStartDate;

    @Column(name = "is_changed_plan_end_date")
    private Boolean isChangedPlanEndDate;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;
}
