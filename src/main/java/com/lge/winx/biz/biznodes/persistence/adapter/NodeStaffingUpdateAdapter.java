package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingUpdatePort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeModuleRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeStaffingUpdateAdapter implements NodeStaffingUpdatePort {

    private final NodeModuleRepository nodeModuleRepository;
    private final NodeWorkstreamRepository nodeWorkstreamRepository;
    private final NodeProjectRepository nodeProjectRepository;
    private final NodeInitiativeRepository nodeInitiativeRepository;

    @Override
    public Optional<NodeModule> findModuleById(Long id) {
        return nodeModuleRepository.findByIdAndIsActiveTrue(id);
    }

    @Override
    public Optional<NodeWorkstream> findWorkstreamById(Long id) {
        return nodeWorkstreamRepository.findByIdAndIsActiveTrue(id);
    }

    @Override
    public Optional<NodeProject> findProjectById(Long id) {
        return nodeProjectRepository.findByIdAndIsActiveTrue(id);
    }

    @Override
    public Optional<NodeInitiative> findInitiativeById(Long id) {
        return nodeInitiativeRepository.findByIdAndIsActiveTrue(id);
    }
}
