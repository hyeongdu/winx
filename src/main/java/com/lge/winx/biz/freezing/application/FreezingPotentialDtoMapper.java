package com.lge.winx.biz.freezing.application;

import com.lge.winx.biz.freezing.api.dto.res.FreezingPotentialHistoryRes;
import com.lge.winx.biz.freezing.persistence.entity.FreezingPotential;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FreezingPotentialDtoMapper {

    private final UserNameByNumericIdMapLoader userNameByNumericIdMapLoader;

    public Map<Long, String> loadRegistererNameMap(Iterable<FreezingPotential> entities) {
        Set<String> raw = new HashSet<>();
        for (FreezingPotential entity : entities) {
            if (entity.getRegId() != null && !entity.getRegId().isBlank()) {
                raw.add(entity.getRegId().trim());
            }
        }
        return userNameByNumericIdMapLoader.loadMap(raw);
    }

    public FreezingPotentialHistoryRes toHistoryRes(
            FreezingPotential entity, Map<Long, String> registererNameByUserId) {
        String registererName = UserNameByNumericIdMapLoader.tryParseUserId(entity.getRegId())
                .map(id -> registererNameByUserId.getOrDefault(id, ""))
                .orElse("");

        return FreezingPotentialHistoryRes.builder()
                .id(entity.getId())
                .year(entity.getYear())
                .month(entity.getMonth())
                .registeredDate(entity.getRegDtm())
                .registererName(registererName)
                .build();
    }
}
