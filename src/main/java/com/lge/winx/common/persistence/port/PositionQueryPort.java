package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.Position;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PositionQueryPort {

    Optional<Position> findByName(String name);

    Optional<Position> findByCode(String code);

    Optional<Position> findTopByCodePrefix(String prefix);

    List<Position> findActiveByCodes(Collection<String> codes);
}
