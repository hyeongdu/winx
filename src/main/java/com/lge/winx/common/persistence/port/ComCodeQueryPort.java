package com.lge.winx.common.persistence.port;

import com.lge.winx.common.persistence.entity.ComCode;
import com.lge.winx.common.persistence.entity.ComGroupCode;
import com.lge.winx.common.persistence.entity.CostCenter;
import com.lge.winx.common.persistence.entity.Currency;
import com.lge.winx.common.persistence.entity.LegalEntity;
import java.util.List;

public interface ComCodeQueryPort {

    List<ComCode> findActiveCodesByGroupCode(String groupCode);

    List<ComCode> findActiveCodesByGroupCodeAndCodeIn(String groupCode, List<String> codes);

    List<ComGroupCode> findAllActiveGroupCodes();

    List<LegalEntity> findActiveLegalEntities();

    List<CostCenter> findActiveCostCenters();

    List<LegalEntity> findLegalEntitiesByCodes(List<String> codes);

    List<CostCenter> findCostCentersByCodes(List<String> codes);

    List<Currency> findActiveCurrencies();
}
