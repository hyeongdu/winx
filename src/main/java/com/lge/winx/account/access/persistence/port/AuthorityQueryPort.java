package com.lge.winx.account.access.persistence.port;

import com.lge.winx.account.access.persistence.entity.Authority;
import java.util.Optional;

public interface AuthorityQueryPort {

    Optional<Authority> findById(Integer id);

    Optional<Authority> findByResponsibilityCode(String responsibilityCode);
}
