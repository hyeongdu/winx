package com.lge.winx.biz.biztree.persistence.repository;

import com.lge.winx.biz.biztree.persistence.entity.NodeWorkstream;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NodeWorkstreamRepository extends JpaRepository<NodeWorkstream, Long> {
    List<NodeWorkstream> findByNodeModuleIdInAndIsActiveTrue(List<Long> nodeModuleIds);
}
