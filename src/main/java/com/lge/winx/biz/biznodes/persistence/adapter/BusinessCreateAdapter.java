package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.BusinessCreatePort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeBusinessRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeModuleRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class BusinessCreateAdapter implements BusinessCreatePort {

    private final NodeBusinessRepository nodeBusinessRepository;
    private final NodeModuleRepository nodeModuleRepository;
    private final NodeWorkstreamRepository nodeWorkstreamRepository;
    private final NodeProjectRepository nodeProjectRepository;
    private final NodeInitiativeRepository nodeInitiativeRepository;

    @Override
    public boolean existsActiveBusinessByName(String businessName) {
        return nodeBusinessRepository.existsByNameAndIsActiveTrue(businessName);
    }

    @Override
    public NodeBusiness saveBusiness(NodeBusiness business) {
        return nodeBusinessRepository.save(business);
    }

    @Override
    public NodeModule saveModule(NodeModule module) {
        return nodeModuleRepository.save(module);
    }

    @Override
    public NodeWorkstream saveWorkstream(NodeWorkstream workstream) {
        return nodeWorkstreamRepository.save(workstream);
    }

    @Override
    public NodeProject saveProject(NodeProject project) {
        return nodeProjectRepository.save(project);
    }

    @Override
    public NodeInitiative saveInitiative(NodeInitiative initiative) {
        return nodeInitiativeRepository.save(initiative);
    }
}
