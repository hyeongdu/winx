package com.lge.winx.biz.biznodes.persistence.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;

public interface NodeWorkstreamRepository extends JpaRepository<NodeWorkstream, Long> {
    java.util.Optional<NodeWorkstream> findByIdAndIsActiveTrue(Long id);

    List<NodeWorkstream> findByNodeModuleIdInAndIsActiveTrue(List<Long> nodeModuleIds);
    List<NodeWorkstream> findByNodeModuleIdAndIsActiveTrue(Long nodeModuleId);

    boolean existsByNodeModuleIdAndNameAndIsActiveTrueAndIdNot(Long nodeModuleId, String name, Long id);
}
