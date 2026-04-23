package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.dto.AuthorityAttributeInfo;
import com.lge.winx.account.access.application.port.AuthorityQueryUseCase;
import com.lge.winx.account.access.persistence.entity.Authority;
import com.lge.winx.account.access.persistence.repository.AuthorityRepository;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class AuthorityQueryService implements AuthorityQueryUseCase {

    private final AuthorityRepository authorityRepository;

    @Override
    public AuthorityAttributeInfo getAuthorityAttributeInfoByResponsibilityCode(String responsibilityCode) {
        Authority authority = authorityRepository.findByResponsibilityCode(responsibilityCode)
                .orElseThrow(() -> {
                    log.error("===> [AuthorityQueryService] authority not found. responsibilityCode={}", responsibilityCode);
                    return new CustomApiException(BaseErrorCode.INVALID_REQUEST, "권한 정보를 찾을 수 없습니다.");
                });

        return new AuthorityAttributeInfo(
                authority.getAttribute6(),
                authority.getAttribute8(),
                authority.getAttribute10(),
                authority.getResponsibilityName());
    }
}
