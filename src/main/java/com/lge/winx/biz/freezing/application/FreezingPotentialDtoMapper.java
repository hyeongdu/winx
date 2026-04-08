package com.lge.winx.biz.freezing.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.freezing.api.dto.res.FreezingPotentialHistoryRes;
import com.lge.winx.biz.freezing.persistence.entity.FreezingPotential;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FreezingPotentialDtoMapper {

    private final UserNameByNumericIdMapLoader userNameByNumericIdMapLoader;
    private final ComCodeQueryUseCase comCodeQueryUseCase;

    public Map<Long, User> loadRegistererUserMap(Iterable<FreezingPotential> entities) {
        Set<String> raw = new HashSet<>();
        for (FreezingPotential entity : entities) {
            if (entity.getRegId() != null && !entity.getRegId().isBlank()) {
                raw.add(entity.getRegId().trim());
            }
        }
        return userNameByNumericIdMapLoader.loadUserMap(raw);
    }

    public Map<String, String> loadPositionNameMap() {
        return comCodeQueryUseCase.getPositions("en").stream()
                .collect(Collectors.toMap(
                        com.lge.winx.common.api.dto.ComCodeResponse::getCode,
                        com.lge.winx.common.api.dto.ComCodeResponse::getName,
                        (a, b) -> a));
    }

    public FreezingPotentialHistoryRes toHistoryRes(
            FreezingPotential entity, Map<Long, User> userByUserId, Map<String, String> positionNameByCode) {
        User user = UserNameByNumericIdMapLoader.tryParseUserId(entity.getRegId())
                .map(userByUserId::get)
                .orElse(null);
        String registererName = (user != null && user.getName() != null && !user.getName().isBlank())
                ? user.getName() : "";
        String registererPosition = user != null
                ? positionNameByCode.getOrDefault(user.getPositionCode(), user.getPositionCode())
                : null;

        return FreezingPotentialHistoryRes.builder()
                .id(entity.getId())
                .year(entity.getYear())
                .month(entity.getMonth())
                .registeredDate(entity.getRegDtm())
                .registererName(registererName)
                .registererPosition(registererPosition)
                .build();
    }
}
