package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasurePeriod;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import java.util.List;

public interface LookUpCodeQueryPort {

    List<MeasureType> getActiveMeasureType();

    List<MeasureFrequency> getActiveMeasureFrequency();

    List<MeasureCustomized> getActiveMeasureCustomized();

    List<MeasureAccount> getActiveMeasureAccount();

    List<MeasurePeriod> getActiveMeasurePeriod();
}
