package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;

public interface BusinessCreatePort {
    boolean existsActiveBusinessByName(String businessName);

    String getNextBusinessCode();

    NodeBusiness saveBusiness(NodeBusiness business);

    NodeModule saveModule(NodeModule module);

    NodeWorkstream saveWorkstream(NodeWorkstream workstream);

    NodeProject saveProject(NodeProject project);

    NodeInitiative saveInitiative(NodeInitiative initiative);
}
