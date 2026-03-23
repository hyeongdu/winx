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
@Table(name = "node_business")
@Getter
@Setter
@NoArgsConstructor
public class NodeBusiness {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "code", length = 20, nullable = false)
    private String code;

    @Column(name = "name", length = 200, nullable = false)
    private String name;

    @Lob
    @Column(name = "description")
    private String description;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "is_hidden", nullable = false)
    private Boolean isHidden;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;

    private NodeBusiness(String code, String name, Boolean isHidden, String regId, LocalDateTime regDtm) {
        this.code = code;
        this.name = name;
        this.description = null;
        this.isActive = true;
        this.isHidden = isHidden;
        this.regId = regId;
        this.regDtm = regDtm;
    }

    public static NodeBusiness create(String code, String name, Boolean isHidden, String regId, LocalDateTime regDtm) {
        return new NodeBusiness(code, name, isHidden, regId, regDtm);
    }

    public void updateBusinessCard(String name, Boolean isHidden, String updId, LocalDateTime updDtm) {
        this.name = name;
        this.isHidden = isHidden;
        this.updId = updId;
        this.updDtm = updDtm;
    }
}
