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
@Table(name = "freezing_overall")
@Getter
@Setter
@NoArgsConstructor
public class FreezingOverall {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "node_business_id", nullable = false)
    private Long nodeBusinessId;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "is_paused", nullable = false)
    private Boolean isPaused;

    @Column(name = "paused_dtm")
    private LocalDateTime pausedDtm;

    @Column(name = "paused_requester_id")
    private Long pausedRequesterId;

    @Column(name = "start_date")
    private LocalDateTime startDate;

    @Column(name = "end_date")
    private LocalDateTime endDate;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
