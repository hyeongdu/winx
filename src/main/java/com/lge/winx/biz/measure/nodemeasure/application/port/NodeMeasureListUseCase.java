package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListResponse;
import org.springframework.data.domain.Page;


/*
*
*   승인일시
*   IL0인경우 Meausre 생성일로 지정
*   IL1 이상인경우 승인일시로 지정
*
*  Current Task
*  Task 중에서 가장 최근(등록일) Task 를 보여준다.
* */
public interface NodeMeasureListUseCase {
    Page<NodeMeasureListResponse> getMeasures(NodeMeasureListRequest request);
}
