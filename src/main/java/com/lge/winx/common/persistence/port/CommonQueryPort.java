package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.ComCode;
import com.lge.winx.common.persistence.entity.ComGroupCode;
import java.util.List;

public interface CommonQueryPort {

    List<ComCode> findActiveCodesByGroupCode(String groupCode);

    List<ComGroupCode> findAllActiveGroupCodes();
}
