package com.lge.winx.content.notice.application.port;

import java.util.Map;
import java.util.Set;

public interface RoleQueryPort {
    Map<String, String> findRoleNamesByCodes(Set<String> roleCodes);
}
