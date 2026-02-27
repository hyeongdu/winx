package com.lge.winx.biz.measure.submission.application.port;

import com.lge.winx.biz.measure.submission.api.dto.response.PotentialStatusItemResponse;
import java.util.List;

public interface PotentialStatusQueryUseCase {

    List<PotentialStatusItemResponse> getPotentialStatus(Long measureId);
}
