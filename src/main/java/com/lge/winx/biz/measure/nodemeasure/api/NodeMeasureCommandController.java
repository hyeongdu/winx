package com.lge.winx.biz.measure.nodemeasure.api;

import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/measure/node-measures")
@RequiredArgsConstructor
public class NodeMeasureCommandController {

    private final NodeMeasureCommandUseCase nodeMeasureCommandUseCase;

    @PostMapping
    @Operation(summary = "Measure 생성", description = "")
    public ResponseEntity<Long> create(@RequestBody CreateNodeMeasureRequest request) {
        Long id = nodeMeasureCommandUseCase.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(id);
    }
}
