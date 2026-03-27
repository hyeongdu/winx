package com.lge.winx.biz.biznodes.persistence.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.shared.code.BaseErrorCode;

@Entity
@Table(name = "node_folder")
@Getter
@Setter
@NoArgsConstructor
public class NodeFolder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "name", length = 200, nullable = false)
    private String name;

    @Lob
    @Column(name = "description")
    private String description;

    @Column(name = "node_business_id", nullable = false)
    private Long nodeBusinessId;

    @Setter(lombok.AccessLevel.NONE)
    // FK id를 쓰기 기준으로 유지하고, 연관객체는 조회 전용으로만 사용한다.
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "node_business_id", insertable = false, updatable = false)
    private NodeBusiness nodeBusiness;

    @Column(name = "pmo_id")
    private Long pmoId;

    @Column(name = "module_leader_id")
    private Long moduleLeaderId;

    @Column(name = "module_controller_id")
    private Long moduleControllerId;

    @Column(name = "board_coach_id")
    private Long boardCoachId;

    @Column(name = "level", nullable = false)
    private Integer level;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;

    public void deactivate(String updId, LocalDateTime updDtm) {
        if (!Boolean.TRUE.equals(this.isActive)) {
            throw new CustomApiException(BaseErrorCode.NODE_DELETE_ALREADY_DELETED);
        }
        this.isActive = false;
        this.updId = updId;
        this.updDtm = updDtm;
    }

    public void activate(String updId, LocalDateTime updDtm) {
        this.isActive = true;
        this.updId = updId;
        this.updDtm = updDtm;
    }
}
