package com.lge.winx.biz.freezing.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserNameByNumericIdMapLoader {

    private final UserQueryPort userQueryPort;

    public Map<Long, String> loadMap(Collection<String> rawUserIdStrings) {
        if (rawUserIdStrings == null || rawUserIdStrings.isEmpty()) {
            return Collections.emptyMap();
        }
        Set<Long> userIds = rawUserIdStrings.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .flatMap(s -> tryParseUserId(s).stream())
                .collect(Collectors.toSet());
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return userQueryPort.findAllById(userIds).stream()
                .collect(Collectors.toMap(
                        User::getId,
                        u -> u.getName() != null ? u.getName() : "",
                        (a, b) -> a));
    }

    public Map<Long, User> loadUserMap(Collection<String> rawUserIdStrings) {
        if (rawUserIdStrings == null || rawUserIdStrings.isEmpty()) {
            return Collections.emptyMap();
        }
        Set<Long> userIds = rawUserIdStrings.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .flatMap(s -> tryParseUserId(s).stream())
                .collect(Collectors.toSet());
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return userQueryPort.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));
    }

    public static Optional<Long> tryParseUserId(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.parseLong(raw.trim()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
