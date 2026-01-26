package com.lge.winx.old.feature.user;

import com.lge.winx.old.domain.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {

    Optional<User> findByIdAndPassword(String id, String password);

    Optional<User> findByIdAndUseYnTrue(String id);

    // 권한 이름으로 사용자 목록 조회 (활성 사용자만)
    // permission_name을 사용 (예: "PMO", "CONTROLLER", "MEASURE_OWNER" 등)
    @Query("SELECT u FROM User u JOIN FETCH u.permission WHERE u.permission.permissionName = :permissionName AND u.useYn = true")
    List<User> findByPermissionPermissionNameAndUseYnTrue(@Param("permissionName") String permissionName);

    // 여러 권한 이름으로 사용자 목록 조회 (활성 사용자만)
    @Query("SELECT DISTINCT u FROM User u JOIN FETCH u.permission WHERE u.permission.permissionName IN :permissionNames AND u.useYn = true")
    List<User> findByPermissionPermissionNameInAndUseYnTrue(@Param("permissionNames") List<String> permissionNames);

    // permission을 함께 로드하여 LazyInitializationException 방지
    @Query("SELECT u FROM User u JOIN FETCH u.permission WHERE u.id = :id")
    Optional<User> findByIdWithPermission(@Param("id") String id);
}
