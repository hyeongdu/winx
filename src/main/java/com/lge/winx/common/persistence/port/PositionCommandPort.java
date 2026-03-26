package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.Position;

public interface PositionCommandPort {

    Position save(Position entity);
}
