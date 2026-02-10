package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureIl2Request;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureIl2SaveUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class NodeMeasureExecutionSaveService implements NodeMeasureIl2SaveUseCase {

    @Override
    public void save(SaveNodeMeasureIl2Request request) {
        // TODO: execution 섹션 저장 로직 구현
    }
}