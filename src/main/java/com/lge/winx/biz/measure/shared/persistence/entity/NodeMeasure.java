package com.lge.winx.biz.measure.shared.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "node_measure")
@Getter
@Setter
@NoArgsConstructor
public class NodeMeasure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "tracking_id", length = 50)
    private String trackingId;

    @Column(name = "name", length = 200)
    private String name;

    @Lob
    @Column(name = "description")
    private String description;

    @Column(name = "measure_level_code", length = 10)
    private String measureLevelCode;

    @Column(name = "node_initiative_id")
    private Long nodeInitiativeId;

    @Column(name = "measure_type_code", length = 50)
    private String measureTypeCode;

    @Column(name = "implementation_risk", length = 50)
    private String implementationRisk;

    @Column(name = "measure_legal_entity_code", length = 50)
    private String measureLegalEntityCode;

    @Column(name = "measure_cost_center_code", length = 50)
    private String measureCostCenterCode;

    @Column(name = "measure_oh_account_code", length = 50)
    private String measureOhAccountCode;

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

    @Column(name = "incremental_measure", length = 50)
    private String incrementalMeasure;

    @Column(name = "measure_status_code", length = 50)
    private String measureStatusCode;

    @Column(name = "measure_frequency_code", length = 50)
    private String measureFrequencyCode;

    @Column(name = "measure_recognition_code", length = 50)
    private String measureRecognitionCode;

    @Column(name = "included_in_bp")
    private Boolean includedInBp;

    @Column(name = "yoy_profit_effect")
    private Boolean yoyProfitEffect;

    @Lob
    @Column(name = "assumption_of_measure")
    private String assumptionOfMeasure;

    @Column(name = "hierarchy_path", length = 300)
    private String hierarchyPath;

    @Column(name = "hierarchy_path_hash")
    private Long hierarchyPathHash;

    @Column(name = "folder_depth")
    private Integer folderDepth;

    @Column(name = "start_year")
    private Integer startYear;

    @Column(name = "end_year")
    private Integer endYear;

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
