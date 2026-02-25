package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import java.util.List;

public interface MeasureApprovalQueryPort {
    List<MeasureApproval> findByIdIn(List<Long> ids);
}
