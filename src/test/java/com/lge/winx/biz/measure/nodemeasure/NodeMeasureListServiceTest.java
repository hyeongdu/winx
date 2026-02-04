package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.repository.NodeBusinessRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeModuleRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureListUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureJpaRepository;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("local")
class NodeMeasureListServiceTest {

    @Autowired
    private NodeMeasureListUseCase nodeMeasureListUseCase;

    @Autowired
    private NodeBusinessRepository nodeBusinessRepository;

    @Autowired
    private NodeModuleRepository nodeModuleRepository;

    @Autowired
    private NodeWorkstreamRepository nodeWorkstreamRepository;

    @Autowired
    private NodeInitiativeRepository nodeInitiativeRepository;

    @Autowired
    private NodeMeasureJpaRepository nodeMeasureJpaRepository;

    @Test
    @Transactional
    void getMeasures_returnsPage() {
        LocalDateTime now = LocalDateTime.now();

        NodeBusiness business = new NodeBusiness();
        business.setName("BIZ-A");
        business.setIsActive(true);
        business.setRegId("SYSTEM");
        business.setRegDtm(now);
        business = nodeBusinessRepository.save(business);

        NodeModule moduleA = new NodeModule();
        moduleA.setName("Module-A");
        moduleA.setNodeBusinessId(business.getId());
        moduleA.setIsActive(true);
        moduleA.setIsTmp(false);
        moduleA.setRegId("SYSTEM");
        moduleA.setRegDtm(now);
        moduleA = nodeModuleRepository.save(moduleA);

        NodeModule moduleB = new NodeModule();
        moduleB.setName("Module-B");
        moduleB.setNodeBusinessId(business.getId());
        moduleB.setIsActive(true);
        moduleB.setIsTmp(false);
        moduleB.setRegId("SYSTEM");
        moduleB.setRegDtm(now);
        moduleB = nodeModuleRepository.save(moduleB);

        NodeWorkstream workstreamA = new NodeWorkstream();
        workstreamA.setName("Workstream-A");
        workstreamA.setNodeModuleId(moduleA.getId());
        workstreamA.setIsActive(true);
        workstreamA.setIsTmp(false);
        workstreamA.setRegId("SYSTEM");
        workstreamA.setRegDtm(now);
        workstreamA = nodeWorkstreamRepository.save(workstreamA);

        NodeWorkstream workstreamB = new NodeWorkstream();
        workstreamB.setName("Workstream-B");
        workstreamB.setNodeModuleId(moduleB.getId());
        workstreamB.setIsActive(true);
        workstreamB.setIsTmp(false);
        workstreamB.setRegId("SYSTEM");
        workstreamB.setRegDtm(now);
        workstreamB = nodeWorkstreamRepository.save(workstreamB);

        NodeInitiative initiativeA = new NodeInitiative();
        initiativeA.setName("Initiative-A");
        initiativeA.setNodeWorkstreamId(workstreamA.getId());
        initiativeA.setIsActive(true);
        initiativeA.setIsTmp(false);
        initiativeA.setRegId("SYSTEM");
        initiativeA.setRegDtm(now);
        initiativeA = nodeInitiativeRepository.save(initiativeA);

        NodeInitiative initiativeB = new NodeInitiative();
        initiativeB.setName("Initiative-B");
        initiativeB.setNodeWorkstreamId(workstreamB.getId());
        initiativeB.setIsActive(true);
        initiativeB.setIsTmp(false);
        initiativeB.setRegId("SYSTEM");
        initiativeB.setRegDtm(now);
        initiativeB = nodeInitiativeRepository.save(initiativeB);

        NodeMeasure measureA = new NodeMeasure();
        measureA.setNodeBusinessId(business.getId());
        measureA.setTrackingId("M00001");
        measureA.setName("Measure-A");
        measureA.setMeasureLevelCode("00");
        measureA.setNodeInitiativeId(initiativeA.getId());
        measureA.setMeasureStatusCode("00");
        measureA.setIsActive(true);
        measureA.setRegId("SYSTEM");
        measureA.setRegDtm(now);
        measureA = nodeMeasureJpaRepository.save(measureA);

        NodeMeasure measureB = new NodeMeasure();
        measureB.setNodeBusinessId(business.getId());
        measureB.setTrackingId("M00002");
        measureB.setName("Measure-B");
        measureB.setMeasureLevelCode("00");
        measureB.setNodeInitiativeId(initiativeB.getId());
        measureB.setMeasureStatusCode("00");
        measureB.setIsActive(true);
        measureB.setRegId("SYSTEM");
        measureB.setRegDtm(now);
        nodeMeasureJpaRepository.save(measureB);

        NodeMeasureListRequest request = new NodeMeasureListRequest();
        request.setModuleId(moduleA.getId());
        request.setPage(0);
        request.setSize(10);

        Page<NodeMeasureListResponse> result = nodeMeasureListUseCase.getMeasures(request);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getId()).isEqualTo(measureA.getId());
        assertThat(result.getContent().get(0).getTrackingId()).isEqualTo("M00001");
    }
}
