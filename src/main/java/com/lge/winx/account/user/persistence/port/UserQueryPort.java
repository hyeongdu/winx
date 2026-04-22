package com.lge.winx.account.user.persistence.port;

import com.lge.winx.account.user.persistence.entity.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserQueryPort {
    Optional<User> findById(Long id);

    List<User> findAllById(Iterable<Long> ids);

    /** 이름 키워드로 사용자 ID 목록 조회 (owner name 검색 전처리용). */
    List<Long> findIdsByNameContaining(String keyword);

    /**
     * 이름 또는 소속 부서명(한글·영문) 키워드로 사용자 ID 목록 조회.
     * 시스템 로그 등 통합 키워드에서 Owner·등록자 매칭에 사용.
     */
    List<Long> findIdsByNameOrDepartmentContaining(String keyword);

    /** 이름 완전일치로 사용자 ID 목록 조회. */
    List<Long> findIdsByName(String name);

    /** 이메일로 사용자 조회 (Mass Upload Measure Owner 등). */
    Optional<User> findByEmail(String email);

    Optional<User> findByUserCode(String userCode);

    List<User> findByEmployeeNumberIn(Collection<String> employeeNumbers);
}
