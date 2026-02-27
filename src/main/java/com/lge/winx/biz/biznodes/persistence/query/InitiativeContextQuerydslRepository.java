package com.lge.winx.biz.biznodes.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeBusiness.nodeBusiness;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeFolder.nodeFolder;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class InitiativeContextQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    public Optional<InitiativeContextDto> findContextByInitiativeId(Long initiativeId) {
        InitiativeContextDto dto = queryFactory
                .select(Projections.constructor(
                        InitiativeContextDto.class,
                        nodeBusiness.id,
                        nodeBusiness.name,
                        nodeModule.id,
                        nodeModule.name,
                        nodeWorkstream.id,
                        nodeWorkstream.name,
                        nodeProject.id,
                        nodeProject.name,
                        nodeInitiative.id,
                        nodeInitiative.name))
                .from(nodeInitiative)
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId)
                                .or(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId)))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeInitiative.nodeBusinessId))
                .where(nodeInitiative.id.eq(initiativeId)
                        .and(nodeInitiative.isActive.isTrue()))
                .fetchOne();
        return Optional.ofNullable(dto);
    }

    public Map<Long, InitiativeContextDto> findContextsByInitiativeIds(List<Long> initiativeIds) {
        if (initiativeIds == null || initiativeIds.isEmpty()) {
            return Collections.emptyMap();
        }

        List<InitiativeContextDto> results = queryFactory
                .select(Projections.constructor(
                        InitiativeContextDto.class,
                        nodeBusiness.id,
                        nodeBusiness.name,
                        nodeModule.id,
                        nodeModule.name,
                        nodeWorkstream.id,
                        nodeWorkstream.name,
                        nodeProject.id,
                        nodeProject.name,
                        nodeInitiative.id,
                        nodeInitiative.name))
                .from(nodeInitiative)
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId)
                                .or(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId)))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeInitiative.nodeBusinessId))
                .where(nodeInitiative.id.in(initiativeIds)
                        .and(nodeInitiative.isActive.isTrue()))
                .fetch();

        return results.stream()
                .filter(dto -> dto.getInitiativeId() != null)
                .collect(Collectors.toMap(
                        InitiativeContextDto::getInitiativeId,
                        dto -> dto,
                        (existing, replacement) -> existing));
    }

    /**
     * 노드(모듈/워크스트림/프로젝트/이니셔티브)에 속한 Initiative ID 목록 조회.
     * <ul>
     *   <li>initiativeId가 주어지면 해당 1건만 (사업 소속·isActive 검증).</li>
     *   <li>projectId만 주어지면 해당 프로젝트 하위 initiative ID 목록.</li>
     *   <li>workstreamId만 주어지면 해당 워크스트림 하위 initiative ID 목록.</li>
     *   <li>moduleId만 주어지면 해당 모듈 하위 initiative ID 목록.</li>
     *   <li>전부 null이면 null 반환 (필터 없음).</li>
     * </ul>
     *
     * @return initiative ID 목록. null이면 initiative 필터 미적용, empty면 해당 노드에 매칭되는 initiative 없음.
     */
    public List<Long> findInitiativeIdsByNode(Long businessId, Long moduleId, Long workstreamId, Long projectId, Long initiativeId) {
        if (businessId == null) {
            return Collections.emptyList();
        }
        if (initiativeId != null) {
            Long one = queryFactory
                    .select(nodeInitiative.id)
                    .from(nodeInitiative)
                    .where(nodeInitiative.id.eq(initiativeId)
                            .and(nodeInitiative.nodeBusinessId.eq(businessId))
                            .and(nodeInitiative.isActive.isTrue()))
                    .fetchOne();
            return one != null ? List.of(one) : Collections.emptyList();
        }
        if (projectId != null || workstreamId != null || moduleId != null) {
            var from = queryFactory
                    .select(nodeInitiative.id)
                    .from(nodeInitiative)
                    .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                    .leftJoin(nodeWorkstream).on(
                            nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId)
                                    .or(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId)))
                    .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId));
            var predicate = nodeInitiative.nodeBusinessId.eq(businessId)
                    .and(nodeInitiative.isActive.isTrue());
            if (moduleId != null) {
                predicate = predicate.and(nodeModule.id.eq(moduleId));
            }
            if (workstreamId != null) {
                predicate = predicate.and(nodeWorkstream.id.eq(workstreamId));
            }
            if (projectId != null) {
                predicate = predicate.and(nodeProject.id.eq(projectId));
            }
            List<Long> ids = from.where(predicate).fetch();
            return ids != null ? ids : Collections.emptyList();
        }
        return null;
    }
}
