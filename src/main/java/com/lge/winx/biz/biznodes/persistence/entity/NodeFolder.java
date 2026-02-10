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
