package com.lge.winx.biz.biznodes.persistence.entity;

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

@Entity
@Table(name = "node_initiative")
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class NodeInitiative {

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

    @Column(name = "node_workstream_id")
    private Long nodeWorkstreamId;

    @Column(name = "node_project_id")
    private Long nodeProjectId;

    @Column(name = "pmo_id")
    private Long pmoId;

    @Column(name = "module_controller_id")
    private Long moduleControllerId;

    @Column(name = "board_coach_id")
    private Long boardCoachId;

    @Column(name = "module_leader_id")
    private Long moduleLeaderId;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "is_tmp", nullable = false)
    private Boolean isTmp;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;

    private NodeInitiative(String name, Long nodeBusinessId, Long nodeWorkstreamId, Long nodeProjectId,
            Long pmoId, Long moduleLeaderId, Long moduleControllerId, Long boardCoachId,
            String regId, LocalDateTime regDtm) {
        this.name = name;
        this.nodeBusinessId = nodeBusinessId;
        this.nodeWorkstreamId = nodeWorkstreamId;
        this.nodeProjectId = nodeProjectId;
        this.pmoId = pmoId;
        this.moduleLeaderId = moduleLeaderId;
        this.moduleControllerId = moduleControllerId;
        this.boardCoachId = boardCoachId;
        this.isActive = true;
        this.isTmp = false;
        this.regId = regId;
        this.regDtm = regDtm;
    }

    public static NodeInitiative create(String name, Long nodeBusinessId, Long nodeWorkstreamId, Long nodeProjectId,
            Long pmoId, Long moduleLeaderId, Long moduleControllerId, Long boardCoachId,
            String regId, LocalDateTime regDtm) {
        return new NodeInitiative(name, nodeBusinessId, nodeWorkstreamId, nodeProjectId,
                pmoId, moduleLeaderId, moduleControllerId, boardCoachId,
                regId, regDtm);
    }

    public void rename(String name, String updId, LocalDateTime updDtm) {
        this.name = name;
        this.updId = updId;
        this.updDtm = updDtm;
    }

    public void changeStaffing(Long pmoId, Long moduleLeaderId, Long moduleControllerId, Long boardCoachId,
            String updId, LocalDateTime updDtm) {
        this.pmoId = pmoId;
        this.moduleLeaderId = moduleLeaderId;
        this.moduleControllerId = moduleControllerId;
        this.boardCoachId = boardCoachId;
        this.updId = updId;
        this.updDtm = updDtm;
    }

    public void deactivate(String updId, LocalDateTime updDtm) {
        this.isActive = false;
        this.updId = updId;
        this.updDtm = updDtm;
    }

    public void activate(String updId, LocalDateTime updDtm) {
        this.isActive = true;
        this.updId = updId;
        this.updDtm = updDtm;
    }

    public void moveToWorkstream(Long workstreamId, String updId, LocalDateTime updDtm) {
        this.nodeWorkstreamId = workstreamId;
        this.nodeProjectId = null;
        this.updId = updId;
        this.updDtm = updDtm;
    }

    public void moveToProject(Long projectId, String updId, LocalDateTime updDtm) {
        this.nodeProjectId = projectId;
        this.nodeWorkstreamId = null;
        this.updId = updId;
        this.updDtm = updDtm;
    }
}
