package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface InitiativeContextQueryPort {

    Optional<InitiativeContextDto> findContextByInitiativeId(Long initiativeId);

    /**
     * 여러 Initiative id 에 대한 컨텍스트를 한 번에 조회.
     * 존재하지 않는 id 는 결과 Map 에 포함되지 않는다.
     */
    Map<Long, InitiativeContextDto> findContextsByInitiativeIds(List<Long> initiativeIds);

    /**
     * 노드(모듈/워크스트림/프로젝트/이니셔티브)에 속한 Initiative ID 목록.
     * initiativeId가 주어지면 해당 1건만, projectId/workstreamId/moduleId면 해당 하위 전체. 전부 null이면 null(필터 없음).
     *
     * @return initiative ID 목록. null = 필터 미적용, empty = 매칭 없음.
     */
    List<Long> findInitiativeIdsByNode(Long businessId, Long moduleId, Long workstreamId, Long projectId, Long initiativeId);
}
