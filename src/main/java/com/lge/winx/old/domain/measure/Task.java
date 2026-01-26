package com.lge.winx.old.domain.measure;

import com.lge.winx.old.domain.common.CommonTaskStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "tasks")
@Getter
@Setter
public class Task {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "measure_id", nullable = false)
    private Measure measure;
    
    @Column(name = "sort_index", nullable = false)
    private Integer sortIndex = 0;
    
    @Column(name = "task_id", length = 50)
    private String taskId;
    
    @Column(name = "task_name", length = 200, nullable = false)
    private String taskName;
    
    // The status_id column is mapped only through the status relationship below
    // No separate @Column mapping to avoid dual mapping violation
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "status_id", referencedColumnName = "id")
    private CommonTaskStatus status;
    
    // Convenience getter for statusId (reads from relationship)
    public Integer getStatusId() {
        return status != null ? status.getId() : null;
    }
    
    // Convenience setter for statusId - service layer should set the status relationship object instead
    // This setter throws an exception to prevent silent failures when code attempts to set statusId directly
    // The service layer must load and set the CommonTaskStatus entity via setStatus() to persist status_id
    public void setStatusId(Integer statusId) {
        throw new UnsupportedOperationException(
            "Task.setStatusId() is not supported. Use Task.setStatus(CommonTaskStatus) instead. " +
            "Load the CommonTaskStatus entity from CommonTaskStatusRepository and set it via setStatus()."
        );
    }
    
    @Column(name = "responsible", length = 100)
    private String responsible;
    
    @Column(name = "plan_start_date")
    private LocalDate planStartDate;
    
    @Column(name = "plan_end_date")
    private LocalDate planEndDate;
    
    @Column(name = "actual_start_date")
    private LocalDate actualStartDate;
    
    @Column(name = "actual_end_date")
    private LocalDate actualEndDate;
    
    @Column(name = "difference_days")
    private Integer differenceDays;
    
    @Column(name = "traffic_light", length = 20)
    private String trafficLight;
    
    @Column(name = "document_file_path", length = 500)
    private String documentFilePath;
    
    @Column(name = "document_file_name", length = 255)
    private String documentFileName;
    
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;
    
    @Column(name = "use_yn", nullable = false)
    private Boolean useYn = true;
    
    @Column(name = "registered_date", nullable = false, updatable = false)
    private LocalDateTime registeredDate;
    
    @Column(name = "modified_date")
    private LocalDateTime modifiedDate;
    
    @PrePersist
    protected void onCreate() {
        registeredDate = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        modifiedDate = LocalDateTime.now();
        // difference_days 계산
        if (planEndDate != null && actualEndDate != null) {
            differenceDays = (int) java.time.temporal.ChronoUnit.DAYS.between(planEndDate, actualEndDate);
        }
    }
}

