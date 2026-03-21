package com.lge.winx.biz.measure.massupload.application.dto;

import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

/**
 * Mass Upload Apply 단계에서 사용하는 컨텍스트.
 * <p>Lookup 맵, 노드 트리 인덱스(이름·부모 기준), 키별 타깃 Initiative 정보를 보관.</p>
 */
@Getter
@Setter
public class ApplyContext {

    // ---------- Lookup (name_en → code 등) ----------
    private Map<String, String> measureTypeNameEnToCode;
    private Map<String, String> legalEntityNameEnToCode;
    /** Department name/name_en → code (Mass UploadInputCodeResolver와 동일 규칙) */
    private Map<String, String> departmentNameEnToCode;
    private Map<String, String> taskStatusNameEnToCode;
    private Map<String, MeasureAccount> accountByNameEn;
    private Map<String, String> frequencyNameEnToCode;
    private Map<String, String> customizedNameToCode;
    private Set<String> ohAccountValidCodes;
    private Map<String, String> ohAccountNameEnToCode;

    // ---------- Node tree index (이름·부모 기준 조회/추가용) ----------
    /** module name (trim, lower) → NodeModule */
    private Map<String, NodeModule> moduleByName = new HashMap<>();
    /** "moduleId:nameLower" → NodeWorkstream */
    private Map<String, NodeWorkstream> workstreamByKey = new HashMap<>();
    /** "workstreamId:nameLower" → NodeProject */
    private Map<String, NodeProject> projectByKey = new HashMap<>();
    /** "projectId:nameLower" → NodeInitiative */
    private Map<String, NodeInitiative> initiativeByProjectKey = new HashMap<>();
    /** "workstreamId:nameLower" → NodeInitiative (project 없이 workstream 직하위) */
    private Map<String, NodeInitiative> initiativeByWorkstreamKey = new HashMap<>();

    // ---------- 키별 타깃 Initiative + staffing (Apply 시 Measure 생성/이동에 사용, Mass Upload 전용) ----------
    private Map<String, TargetInitiativeWithStaffing> keyToTargetContext = new HashMap<>();

    public void putTargetContext(String key, TargetInitiativeWithStaffing target) {
        keyToTargetContext.put(key, target);
    }

    public TargetInitiativeWithStaffing getTargetContext(String key) {
        return keyToTargetContext.get(key);
    }
}
