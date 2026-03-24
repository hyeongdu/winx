package com.lge.winx.account.access.persistence.repository;

import com.lge.winx.account.access.persistence.entity.UserAuthority;
import com.lge.winx.account.access.persistence.repository.projection.UserBusinessRoleCodeProjection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAuthorityAccessRepository extends JpaRepository<UserAuthority, Long> {

    @Query("""
            select count(a) > 0
            from UserAuthority ua
            join User u on u.userCode = ua.userCode and u.useFlag = 'Y'
            join Authority a on a.responsibilityCode = ua.responsibilityCode
                and a.responsibilityOptionCode = ua.responsibilityOptionCode
                and a.useFlag = 'Y'
            where u.ifUserId = :userId
              and ua.useFlag = 'Y'
              and ua.responsibilityOptionCode = 'S0000'
              and a.roleCode = '06'
            """)
    boolean existsSystemAdminByUserId(@Param("userId") Long userId);

    @Query("""
            select a.roleCode
            from UserAuthority ua
            join User u on u.userCode = ua.userCode and u.useFlag = 'Y'
            join NodeBusiness nb on nb.code = ua.responsibilityOptionCode and nb.isActive = true
            join Authority a on a.responsibilityCode = ua.responsibilityCode
                and a.responsibilityOptionCode = nb.code
                and a.useFlag = 'Y'
            where u.ifUserId = :userId
              and nb.id = :businessId
              and ua.useFlag = 'Y'
              and a.roleCode is not null
            """)
    List<String> findActiveRoleCodesByUserIdAndBusinessId(@Param("userId") Long userId,
            @Param("businessId") Long businessId);

    @Query("""
            select nb.id as nodeBusinessId,
                   a.roleCode as roleCode
            from UserAuthority ua
            join User u on u.userCode = ua.userCode and u.useFlag = 'Y'
            join NodeBusiness nb on nb.code = ua.responsibilityOptionCode and nb.isActive = true
            join Authority a on a.responsibilityCode = ua.responsibilityCode
                and a.responsibilityOptionCode = nb.code
                and a.useFlag = 'Y'
            where u.ifUserId = :userId
              and ua.useFlag = 'Y'
              and a.roleCode is not null
            """)
    List<UserBusinessRoleCodeProjection> findActiveRoleCodesByUserId(@Param("userId") Long userId);

    @Query("""
            select distinct nb.id
            from UserAuthority ua
            join User u on u.userCode = ua.userCode and u.useFlag = 'Y'
            join NodeBusiness nb on nb.code = ua.responsibilityOptionCode and nb.isActive = true
            join Authority a on a.responsibilityCode = ua.responsibilityCode
                and a.responsibilityOptionCode = nb.code
                and a.useFlag = 'Y'
            where u.ifUserId = :userId
              and ua.useFlag = 'Y'
              and a.roleCode is not null
            """)
    List<Long> findActiveBusinessIdsByUserId(@Param("userId") Long userId);

    @Query("""
            select distinct u.ifUserId
            from UserAuthority ua
            join User u on u.userCode = ua.userCode and u.useFlag = 'Y'
            join NodeBusiness nb on nb.code = ua.responsibilityOptionCode and nb.isActive = true
            join Authority a on a.responsibilityCode = ua.responsibilityCode
                and a.responsibilityOptionCode = nb.code
                and a.useFlag = 'Y'
            where nb.id = :businessId
              and ua.useFlag = 'Y'
              and a.roleCode in :roleCodes
            """)
    List<Long> findActiveUserIdsByBusinessIdAndRoleCodes(@Param("businessId") Long businessId,
            @Param("roleCodes") List<String> roleCodes);

    @Query("""
            select distinct u.ifUserId
            from UserAuthority ua
            join User u on u.userCode = ua.userCode and u.useFlag = 'Y'
            join NodeBusiness nb on nb.code = ua.responsibilityOptionCode and nb.isActive = true
            join Authority a on a.responsibilityCode = ua.responsibilityCode
                and a.responsibilityOptionCode = nb.code
                and a.useFlag = 'Y'
            where nb.id = :businessId
              and ua.useFlag = 'Y'
              and a.roleCode is not null
            """)
    List<Long> findActiveUserIdsByBusinessIdWithAssignedRole(@Param("businessId") Long businessId);

    List<UserAuthority> findByUserCodeAndResponsibilityOptionCode(String userCode, String responsibilityOptionCode);
}
