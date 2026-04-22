package com.lge.winx.account.access.persistence.repository;

import com.lge.winx.account.access.persistence.entity.SystemUserAuthority;
import com.lge.winx.account.access.persistence.repository.projection.UserBusinessRoleCodeProjection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserAuthorityAccessRepository extends JpaRepository<SystemUserAuthority, Long> {

    /*
     * 시스템 관리자 판정 기준
     * - USER_AUTHORITY.responsibility_option_code = 'S0000'
     * - USER_AUTHORITY.use_flag = 'Y'
     * - AUTHORITY.use_flag = 'Y'
     * - AUTHORITY.role_code = '06'
     *
     * 조회 결과가 없으면 아래 순서로 데이터 확인
     * 1. user.id / user_code / is_active
     * 2. USER_AUTHORITY.user_code / responsibility_option_code / responsibility_code / use_flag
     * 3. AUTHORITY.responsibility_code / role_code / use_flag
     */
    @Query("""
            select count(a) > 0
            from SystemUserAuthority ua
            join User u on u.userCode = ua.userCode and u.isActive = true
            join Authority a on a.responsibilityCode = ua.responsibilityCode
            where u.id = :userId
              and ua.useFlag = 'Y'
              and ua.responsibilityOptionCode = 'S0000'
              and a.useFlag = 'Y'
              and a.roleCode = '06'
            """)
    boolean existsSystemAdminByUserId(@Param("userId") Long userId);

    /*
     * 권한 조회 기준
     * - user.id -> user.user_code
     * - USER_AUTHORITY.user_code + responsibility_option_code(사업코드)
     * - USER_AUTHORITY.use_flag = 'Y'
     * - USER_AUTHORITY.responsibility_code -> AUTHORITY.responsibility_code
     * - AUTHORITY.use_flag = 'Y'
     * - AUTHORITY.role_code 반환
     *
     * 조회 결과가 없으면 아래 순서로 데이터 확인
     * 1. user.id / user_code / is_active
     * 2. node_business.id / code / is_active
     * 3. USER_AUTHORITY.user_code / responsibility_option_code / responsibility_code / use_flag
     * 4. AUTHORITY.responsibility_code / role_code / use_flag
     */
    @Query("""
            select a.roleCode
            from SystemUserAuthority ua
            join User u on u.userCode = ua.userCode and u.isActive = true
            join NodeBusiness nb on nb.code = ua.responsibilityOptionCode and nb.isActive = true
            join Authority a on a.responsibilityCode = ua.responsibilityCode
            where u.id = :userId
              and nb.id = :businessId
              and ua.useFlag = 'Y'
              and a.useFlag = 'Y'
              and a.roleCode is not null
            """)
    List<String> findActiveRoleCodesByUserIdAndBusinessId(@Param("userId") Long userId,
            @Param("businessId") Long businessId);

    @Query("""
            select nb.id as nodeBusinessId,
                   a.roleCode as roleCode
            from SystemUserAuthority ua
            join User u on u.userCode = ua.userCode and u.isActive = true
            join NodeBusiness nb on nb.code = ua.responsibilityOptionCode and nb.isActive = true
            join Authority a on a.responsibilityCode = ua.responsibilityCode
            where u.id = :userId
              and ua.useFlag = 'Y'
              and a.useFlag = 'Y'
              and a.roleCode is not null
            """)
    List<UserBusinessRoleCodeProjection> findActiveRoleCodesByUserId(@Param("userId") Long userId);

    @Query("""
            select distinct nb.id
            from SystemUserAuthority ua
            join User u on u.userCode = ua.userCode and u.isActive = true
            join NodeBusiness nb on nb.code = ua.responsibilityOptionCode and nb.isActive = true
            join Authority a on a.responsibilityCode = ua.responsibilityCode
            where u.id = :userId
              and ua.useFlag = 'Y'
              and a.useFlag = 'Y'
              and a.roleCode is not null
            """)
    List<Long> findActiveBusinessIdsByUserId(@Param("userId") Long userId);

    @Query("""
            select distinct u.id
            from SystemUserAuthority ua
            join User u on u.userCode = ua.userCode and u.isActive = true
            join NodeBusiness nb on nb.code = ua.responsibilityOptionCode and nb.isActive = true
            join Authority a on a.responsibilityCode = ua.responsibilityCode
            where nb.id = :businessId
              and ua.useFlag = 'Y'
              and a.useFlag = 'Y'
              and a.roleCode in :roleCodes
            """)
    List<Long> findActiveUserIdsByBusinessIdAndRoleCodes(@Param("businessId") Long businessId,
            @Param("roleCodes") List<String> roleCodes);

    @Query("""
            select distinct u.id
            from SystemUserAuthority ua
            join User u on u.userCode = ua.userCode and u.isActive = true
            join NodeBusiness nb on nb.code = ua.responsibilityOptionCode and nb.isActive = true
            join Authority a on a.responsibilityCode = ua.responsibilityCode
            where nb.id = :businessId
              and ua.useFlag = 'Y'
              and a.useFlag = 'Y'
              and a.roleCode is not null
            """)
    List<Long> findActiveUserIdsByBusinessIdWithAssignedRole(@Param("businessId") Long businessId);

    List<SystemUserAuthority> findByUserCodeAndResponsibilityOptionCode(String userCode, String responsibilityOptionCode);

    List<SystemUserAuthority> findByUserCode(String userCode);
}
