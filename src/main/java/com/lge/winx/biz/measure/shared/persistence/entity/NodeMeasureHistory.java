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
import org.hibernate.annotations.DynamicInsert;

/**
 * measure history (node_measure_history).
 * <ul>
 *   <li>그 시점에 저장된 모든 데이터를 그대로 보관한다 (스냅샷).</li>
 *   <li>변경된 항목은 is_changed_* 로 구분한다.</li>
 *   <li>당시에 없던 컬럼(추가된 필드 등)만 null 로 둔다.</li>
 * </ul>
 */
@Entity
@Table(name = "node_measure_history")
@Getter
@Setter
@NoArgsConstructor
@DynamicInsert
public class NodeMeasureHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "node_measure_id")
    private Long nodeMeasureId;

    @Column(name = "node_business_id")
    private Long nodeBusinessId;

    @Column(name = "tracking_id", length = 50)
    private String trackingId;

    @Lob
    @Column(name = "description")
    private String description;

    @Column(name = "measure_level_code", length = 10)
    private String measureLevelCode;

    @Column(name = "measure_type_code", length = 50)
    private String measureTypeCode;

    @Column(name = "measure_owner_id")
    private Long measureOwnerId;

    @Column(name = "pmo_id")
    private Long pmoId;

    @Column(name = "module_controller_id")
    private Long moduleControllerId;

    @Column(name = "module_leader_id")
    private Long moduleLeaderId;

    @Column(name = "board_coach_id")
    private Long boardCoachId;

    @Column(name = "measure_status_code", length = 50)
    private String measureStatusCode;

    @Column(name = "measure_frequency_code", length = 50)
    private String measureFrequencyCode;

    @Column(name = "measure_customized_code", length = 50)
    private String measureCustomizedCode;

    @Column(name = "from_node_module_id")
    private Long fromNodeModuleId;

    @Column(name = "to_node_module_id")
    private Long toNodeModuleId;

    @Column(name = "node_initiative_id")
    private Long nodeInitiativeId;

    @Lob
    @Column(name = "assumption_of_measure")
    private String assumptionOfMeasure;

    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "version")
    private Integer version;

    @Column(name = "measure_change_type_code", length = 20)
    private String measureChangeTypeCode;

    @Column(name = "is_changed_description")
    private Boolean isChangedDescription;

    @Column(name = "is_changed_measure_level_code")
    private Boolean isChangedMeasureLevelCode;

    @Column(name = "is_changed_measure_owner_id")
    private Boolean isChangedMeasureOwnerId;

    @Column(name = "is_changed_pmo_id")
    private Boolean isChangedPmoId;

    @Column(name = "is_changed_module_controller_id")
    private Boolean isChangedModuleControllerId;

    @Column(name = "is_changed_module_leader_id")
    private Boolean isChangedModuleLeaderId;

    @Column(name = "is_changed_board_coach_id")
    private Boolean isChangedBoardCoachId;

    @Column(name = "is_changed_is_active")
    private Boolean isChangedIsActive;

    @Column(name = "is_changed_measure_status_code")
    private Boolean isChangedMeasureStatusCode;

    @Column(name = "is_changed_measure_type_code")
    private Boolean isChangedMeasureTypeCode;

    @Column(name = "is_changed_measure_frequency_code")
    private Boolean isChangedMeasureFrequencyCode;

    @Column(name = "is_changed_measure_customized_code")
    private Boolean isChangedMeasureCustomizedCode;

    @Column(name = "is_changed_assumption_of_measure")
    private Boolean isChangedAssumptionOfMeasure;

    @Column(name = "is_changed_node_module_id")
    private Boolean isChangedNodeModuleId;

    @Column(name = "is_changed_node_initiative_id")
    private Boolean isChangedNodeInitiativeId;

    @Column(name = "currency_code", length = 10)
    private String currencyCode;

    @Column(name = "is_changed_currency_code")
    private Boolean isChangedCurrencyCode;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;
}
