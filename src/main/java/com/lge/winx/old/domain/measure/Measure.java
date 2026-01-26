package com.lge.winx.old.domain.measure;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.lge.winx.old.domain.common.CommonCostCenter;
import com.lge.winx.old.domain.common.CommonLegalEntity;
import com.lge.winx.old.domain.common.CommonMeasureCategory;
import com.lge.winx.old.domain.common.CommonMeasureStatus;
import com.lge.winx.old.domain.common.CommonOhAccount;
import com.lge.winx.old.domain.hierarchy.Folder;
import com.lge.winx.old.domain.hierarchy.Initiative;
import com.lge.winx.old.domain.hierarchy.Module;
import com.lge.winx.old.domain.hierarchy.Project;
import com.lge.winx.old.domain.hierarchy.Workstream;
import com.lge.winx.old.domain.user.User;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;

import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "node_measures")

@Getter
@Setter
public class Measure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "measure_id", length = 50, unique = true, nullable = false)
    private String measureId;

    @Column(name = "name", length = 200, nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creator_id", nullable = false)
    private User creator;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gate_level", referencedColumnName = "status_code", nullable = false)
    private CommonMeasureStatus gateLevel;

    // 부모 노드 (MOD, WS, PRJ, INI 중 하나)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "module_id")
    private Module module;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workstream_id")
    private Workstream workstream;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "initiative_id")
    private Initiative initiative;

    // 최상위 폴더 (성능 최적화용)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "root_folder_id")
    private Folder rootFolder;

    @Column(name = "hierarchy_path", length = 300)
    private String hierarchyPath;

    @Column(name = "hierarchy_path_hash")
    private Long hierarchyPathHash;

    @Column(name = "folder_depth")
    private Integer folderDepth;

    // Measure 상세 정보
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "measure_type_id")
    private CommonMeasureCategory measureType;

    @Column(name = "implementation_risk", length = 50)
    private String implementationRisk;

    @Column(name = "module_leader_id", length = 100)
    private String moduleLeaderId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "legal_entity_id")
    private CommonLegalEntity legalEntity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cost_center_id")
    private CommonCostCenter costCenter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "oh_account_id")
    private CommonOhAccount ohAccount;
    @Column(name = "measure_owner", length = 100)
    private String measureOwner;

    @Column(name = "board_coach_id", length = 100)
    private String boardCoachId;

    @Column(name = "pmo_id", length = 100)
    private String pmoId;

    @Column(name = "controller_id", length = 100)
    private String controllerId;

    @Column(name = "incremental_measure", length = 50)
    private String incrementalMeasure;

    @Column(name = "frequency", length = 50)
    private String frequency;

    @Column(name = "included_in_financial_planning", length = 50)
    private String includedInFinancialPlanning;

    @Column(name = "documentation_of_assumptions", columnDefinition = "TEXT")
    private String documentationOfAssumptions;

    @OneToMany(mappedBy = "measure", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)

    private List<Task> tasks = new ArrayList<>();

    @OneToMany(mappedBy = "measure", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)

    private List<Potential> potentials = new ArrayList<>();

    @Column(name = "use_yn", nullable = false)
    private Boolean useYn = true;

    @Column(name = "registered_date", nullable = false, updatable = false)
    private LocalDateTime registeredDate;

    @Column(name = "modified_date")
    private LocalDateTime modifiedDate;

    @PrePersist
    protected void onCreate() {
        registeredDate = LocalDateTime.now();
        // gateLevel 기본값 설정은 MeasureEntityListener에서 처리
    }

    @PreUpdate
    protected void onUpdate() {
        modifiedDate = LocalDateTime.now();
    }
}
