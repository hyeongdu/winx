package com.lge.winx.biz.measure.shared.persistence.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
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
import lombok.ToString;

import org.hibernate.annotations.DynamicInsert;

@Entity
@Table(name = "node_measure")
@Getter
@Setter
@NoArgsConstructor
@DynamicInsert
@ToString
public class NodeMeasure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "node_business_id", nullable = false)
    private Long nodeBusinessId;

    // FK id를 쓰기 기준으로 유지하고, 연관객체는 조회 전용으로만 사용한다.
    @JsonIgnore
    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "node_business_id", insertable = false, updatable = false)
    private NodeBusiness nodeBusiness;

    @Column(name = "tracking_id", length = 50, nullable = false)
    private String trackingId;

    @Column(name = "name", length = 200, nullable = false)
    private String name;

    @Column(name = "is_auth_inheritance_detached", nullable = false)
    private Boolean isAuthInheritanceDetached = false;

    @Lob
    @Column(name = "description")
    private String description;

    @Column(name = "measure_level_code", length = 10, nullable = false)
    private String measureLevelCode;

    @Column(name = "node_initiative_id", nullable = false)
    private Long nodeInitiativeId;

    @JsonIgnore
    @ToString.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "node_initiative_id", insertable = false, updatable = false)
    private NodeInitiative nodeInitiative;

    @Column(name = "measure_type_code", length = 50)
    private String measureTypeCode;

    @Column(name = "measure_legal_entity_code", length = 50)
    private String measureLegalEntityCode;

    @Column(name = "measure_cost_center_code", length = 50)
    private String measureCostCenterCode;

    @Column(name = "department_code", length = 50)
    private String departmentCode;

    @Column(name = "measure_account_code", length = 50)
    private String measureAccountCode;

    @Column(name = "measure_owner_id")
    private Long measureOwnerId;

    @Column(name = "pmo_id")
    private Long pmoId;

    @Column(name = "module_leader_id")
    private Long moduleLeaderId;

    @Column(name = "module_controller_id")
    private Long moduleControllerId;

    @Column(name = "board_coach_id")
    private Long boardCoachId;

    @Column(name = "measure_status_code", length = 50, nullable = false)
    private String measureStatusCode;

    @Column(name = "measure_frequency_code", length = 50)
    private String measureFrequencyCode;

    @Column(name = "measure_customized_code", length = 50)
    private String measureCustomizedCode;

    @Column(name = "currency_code", length = 10, nullable = false)
    private String currencyCode = "KRW";

    @Lob
    @Column(name = "assumption_of_measure")
    private String assumptionOfMeasure;

    @Lob
    @Column(name = "realization_comment")
    private String realizationComment;

    @Column(name = "is_secured", nullable = false)
    private Boolean isSecured = false;

    @Column(name = "start_year")
    private Integer startYear;

    @Column(name = "end_year")
    private Integer endYear;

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

    public void activate(String updId, LocalDateTime updDtm) {
        this.isActive = true;
        this.updId = updId;
        this.updDtm = updDtm;
    }
}
