package com.lge.winx.biz.biztree.persistence.entity;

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

    @Column(name = "name", length = 200)
    private String name;

    @Lob
    @Column(name = "description")
    private String description;

    @Column(name = "node_business_id")
    private Long nodeBusinessId;

    @Column(name = "parent_folder_id")
    private Long parentFolderId;

    @Column(name = "pmo_id")
    private Long pmoId;

    @Column(name = "module_leader_id")
    private Long moduleLeaderId;

    @Column(name = "module_controller_id")
    private Long moduleControllerId;

    @Column(name = "level")
    private Integer level;

    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "folder_path", length = 200)
    private String folderPath;

    @Column(name = "folder_path_hash")
    private Long folderPathHash;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}

