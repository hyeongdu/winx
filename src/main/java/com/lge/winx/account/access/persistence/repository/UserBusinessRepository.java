package com.lge.winx.account.access.persistence.repository;

import com.lge.winx.account.access.persistence.entity.UserBusiness;
import com.lge.winx.account.access.persistence.repository.projection.UserBusinessRoleCodeProjection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserBusinessRepository extends JpaRepository<UserBusiness, Long> {

    @Query("""
            select ub.roleCode
            from UserBusiness ub
            where ub.userId = :userId
              and ub.nodeBusinessId = :businessId
              and ub.isActive = true
            """)
    Optional<String> findRoleCodeByUserIdAndBusinessId(@Param("userId") Long userId,
            @Param("businessId") Long businessId);

    @Query("""
            select ub.nodeBusinessId as nodeBusinessId,
                   ub.roleCode as roleCode
            from UserBusiness ub
            where ub.userId = :userId
              and ub.isActive = true
            """)
    List<UserBusinessRoleCodeProjection> findActiveRoleCodesByUserId(@Param("userId") Long userId);

    @Query("""
            select distinct ub.nodeBusinessId
            from UserBusiness ub
            where ub.userId = :userId
              and ub.isActive = true
            """)
    List<Long> findActiveBusinessIdsByUserId(@Param("userId") Long userId);
}
