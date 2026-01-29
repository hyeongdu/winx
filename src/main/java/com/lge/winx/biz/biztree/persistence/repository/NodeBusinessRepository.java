package com.lge.winx.biz.biztree.persistence.repository;

import com.lge.winx.biz.biztree.persistence.entity.NodeBusiness;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NodeBusinessRepository extends JpaRepository<NodeBusiness, Long> {
    Optional<NodeBusiness> findByIdAndIsActiveTrue(Long id);
}
