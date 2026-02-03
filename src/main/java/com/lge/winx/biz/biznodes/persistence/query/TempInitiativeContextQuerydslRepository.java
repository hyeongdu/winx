package com.lge.winx.biz.biznodes.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeBusiness.nodeBusiness;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
@Slf4j
public class TempInitiativeContextQuerydslRepository {

        private final JPAQueryFactory queryFactory;

        public Optional<InitiativeContextDto> findTempContextByBusinessId(Long businessId) {
                List<InitiativeContextDto> result = queryFactory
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
                                .from(nodeBusiness)
                                .join(nodeModule).on(
                                                nodeModule.nodeBusinessId.eq(nodeBusiness.id)
                                                                .and(nodeModule.isTmp.isTrue())
                                                                .and(nodeModule.isActive.isTrue()))
                                .join(nodeWorkstream).on(
                                                nodeWorkstream.nodeModuleId.eq(nodeModule.id)
                                                                .and(nodeWorkstream.isTmp.isTrue())
                                                                .and(nodeWorkstream.isActive.isTrue()))
                                .join(nodeProject).on(
                                                nodeProject.nodeWorkstreamId.eq(nodeWorkstream.id)
                                                                .and(nodeProject.isTmp.isTrue())
                                                                .and(nodeProject.isActive.isTrue()))
                                .join(nodeInitiative).on(
                                                nodeInitiative.nodeProjectId.eq(nodeProject.id)
                                                                .and(nodeInitiative.isTmp.isTrue())
                                                                .and(nodeInitiative.isActive.isTrue()))
                                .where(nodeBusiness.id.eq(businessId)
                                                .and(nodeBusiness.isActive.isTrue()))
                                .orderBy(nodeInitiative.regDtm.desc(), nodeInitiative.id.desc())
                                .limit(2)
                                .fetch();

                if (result.size() > 1) {
                        log.warn("Temp context duplicated. businessId={}, initiativeIds=[{}, {}]",
                                        businessId,
                                        result.get(0).getInitiativeId(),
                                        result.get(1).getInitiativeId());
                }

                if (result.isEmpty()) {
                        logMissingStage(businessId);
                        return Optional.empty();
                }
                return Optional.of(result.get(0));
        }

        // 단계별로 “어느 테이블에서 끊겼는지”를 로그로 찍기 위해
        private void logMissingStage(Long businessId) {
                Long businessExists = queryFactory
                                .select(nodeBusiness.id)
                                .from(nodeBusiness)
                                .where(nodeBusiness.id.eq(businessId)
                                                .and(nodeBusiness.isActive.isTrue()))
                                .fetchFirst();
                if (businessExists == null) {
                        log.warn("Temp context missing: business not found or inactive. businessId={}", businessId);
                        return;
                }

                List<Long> moduleIds = queryFactory
                                .select(nodeModule.id)
                                .from(nodeModule)
                                .where(nodeModule.nodeBusinessId.eq(businessId)
                                                .and(nodeModule.isTmp.isTrue())
                                                .and(nodeModule.isActive.isTrue()))
                                .fetch();
                if (moduleIds.isEmpty()) {
                        log.warn("Temp context missing: temp module not found. businessId={}", businessId);
                        return;
                }

                List<Long> workstreamIds = queryFactory
                                .select(nodeWorkstream.id)
                                .from(nodeWorkstream)
                                .where(nodeWorkstream.nodeModuleId.in(moduleIds)
                                                .and(nodeWorkstream.isTmp.isTrue())
                                                .and(nodeWorkstream.isActive.isTrue()))
                                .fetch();
                if (workstreamIds.isEmpty()) {
                        log.warn("Temp context missing: temp workstream not found. businessId={}, moduleIds={}",
                                        businessId, moduleIds);
                        return;
                }

                List<Long> projectIds = queryFactory
                                .select(nodeProject.id)
                                .from(nodeProject)
                                .where(nodeProject.nodeWorkstreamId.in(workstreamIds)
                                                .and(nodeProject.isTmp.isTrue())
                                                .and(nodeProject.isActive.isTrue()))
                                .fetch();
                if (projectIds.isEmpty()) {
                        log.warn("Temp context missing: temp project not found. businessId={}, workstreamIds={}",
                                        businessId, workstreamIds);
                        return;
                }

                List<Long> initiativeIds = queryFactory
                                .select(nodeInitiative.id)
                                .from(nodeInitiative)
                                .where(nodeInitiative.nodeProjectId.in(projectIds)
                                                .and(nodeInitiative.isTmp.isTrue())
                                                .and(nodeInitiative.isActive.isTrue()))
                                .fetch();
                if (initiativeIds.isEmpty()) {
                        log.warn("Temp context missing: temp initiative not found. businessId={}, projectIds={}",
                                        businessId, projectIds);
                        return;
                }

                log.warn("Temp context missing: unknown reason. businessId={}", businessId);
        }
}
