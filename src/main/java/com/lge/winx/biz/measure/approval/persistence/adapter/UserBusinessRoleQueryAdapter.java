package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.persistence.port.UserBusinessRoleQueryPort;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/**
 * UserBusiness 역할 조회 Adapter (스텁).
 * 다른 개발자가 실제 구현 예정. 현재는 Optional.empty() 반환 → PMO 대리 승인 불가, 현재 승인자만 승인 가능.
 */
@Repository
public class UserBusinessRoleQueryAdapter implements UserBusinessRoleQueryPort {

    @Override
    public Optional<String> findRoleCode(String userId, Long businessId) {
        // TODO: 다른 개발자 구현 예정
        return Optional.empty();
    }
}
