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
import lombok.Setter;

@Entity
@Table(name = "node_initiative")
@Getter
@Setter
@NoArgsConstructor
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

    @Column(name = "node_workstream_id")
    private Long nodeWorkstreamId;

    @Column(name = "node_project_id")
    private Long nodeProjectId;

    @Column(name = "pmo_id", nullable = false)
    private Long pmoId;

    @Column(name = "module_controller_id", nullable = false)
    private Long moduleControllerId;

    @Column(name = "board_coach_id", nullable = false)
    private Long boardCoachId;

    @Column(name = "module_leader_id", nullable = false)
    private Long moduleLeaderId;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false, insertable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
