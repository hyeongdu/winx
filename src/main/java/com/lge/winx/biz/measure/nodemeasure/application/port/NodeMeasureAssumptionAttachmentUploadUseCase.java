package com.lge.winx.biz.measure.nodemeasure.application.port;

import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface NodeMeasureAssumptionAttachmentUploadUseCase {

    List<Long> upload(Long measureId, List<MultipartFile> files);
}
