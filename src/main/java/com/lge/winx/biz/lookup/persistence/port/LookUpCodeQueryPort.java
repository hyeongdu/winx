package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import java.util.List;
import java.util.Optional;

public interface LookUpCodeQueryPort {

    List<MeasureType> getActiveMeasureType();

    List<MeasureFrequency> getActiveMeasureFrequency();

    List<MeasureCustomized> getActiveMeasureCustomized();

    List<MeasureAccount> getActiveMeasureAccount();

    Optional<MeasureType> findMeasureTypeByCode(String code);

    Optional<MeasureFrequency> findMeasureFrequencyByCode(String code);

    Optional<MeasureCustomized> findMeasureCustomizedByCode(String code);

    Optional<MeasureAccount> findMeasureAccountByCode(String code);
}
