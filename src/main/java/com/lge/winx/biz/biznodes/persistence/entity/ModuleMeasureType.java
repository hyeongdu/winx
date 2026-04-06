package com.lge.winx.biz.biznodes.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "module_measure_type",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_module_measure_type",
                columnNames = {"node_module_id", "measure_type_code"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ModuleMeasureType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "node_module_id", nullable = false)
    private Long nodeModuleId;

    @Column(name = "measure_type_code", length = 50, nullable = false)
    private String measureTypeCode;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    private ModuleMeasureType(Long nodeModuleId, String measureTypeCode, String regId, LocalDateTime regDtm) {
        this.nodeModuleId = nodeModuleId;
        this.measureTypeCode = measureTypeCode;
        this.regId = regId;
        this.regDtm = regDtm;
    }

    public static ModuleMeasureType create(Long nodeModuleId, String measureTypeCode, String regId,
            LocalDateTime regDtm) {
        return new ModuleMeasureType(nodeModuleId, measureTypeCode, regId, regDtm);
    }
}
