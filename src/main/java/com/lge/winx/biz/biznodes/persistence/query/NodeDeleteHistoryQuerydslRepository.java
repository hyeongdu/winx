package com.lge.winx.biz.biznodes.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeDeleteHistory.nodeDeleteHistory;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeDeleteHistoryDetail.nodeDeleteHistoryDetail;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeFolder.nodeFolder;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

import com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistoryHeadDto;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.StringExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeDeleteHistoryQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    public Page<NodeDeleteHistoryHeadDto> findTopDetailPage(Long businessId, String keyword,
            LocalDateTime start, LocalDateTime end, Pageable pageable) {
        var detailAlias = new com.lge.winx.biz.biznodes.persistence.entity.QNodeDeleteHistoryDetail("detailAlias");
        BooleanExpression base = nodeDeleteHistory.isRollback.isFalse()
                .and(nodeDeleteHistory.nodeBusinessId.eq(businessId));
        if (start != null && end != null) {
            base = base.and(nodeDeleteHistory.regDtm.goe(start)
                    .and(nodeDeleteHistory.regDtm.lt(end)));
        } else if (start != null) {
            base = base.and(nodeDeleteHistory.regDtm.goe(start));
        } else if (end != null) {
            base = base.and(nodeDeleteHistory.regDtm.lt(end));
        }

        var minCode = JPAExpressions.select(detailAlias.nodeDeleteTableCode.min())
                .from(detailAlias)
                .where(detailAlias.nodeDeleteHistoryId.eq(nodeDeleteHistory.id));

        if (keyword == null || keyword.isBlank()) {
            List<NodeDeleteHistoryHeadDto> content = queryFactory
                    .select(com.querydsl.core.types.Projections.constructor(
                            NodeDeleteHistoryHeadDto.class,
                            nodeDeleteHistory.id,
                            nodeDeleteHistoryDetail.nodeDeleteTableCode,
                            nodeDeleteHistoryDetail.nodeRefId,
                            nodeDeleteHistory.regDtm,
                            nodeDeleteHistory.regId
                    ))
                    .from(nodeDeleteHistory)
                    .join(nodeDeleteHistoryDetail).on(
                            nodeDeleteHistoryDetail.nodeDeleteHistoryId.eq(nodeDeleteHistory.id)
                                    .and(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq(minCode)))
                    .where(base)
                    .orderBy(nodeDeleteHistory.regDtm.desc(), nodeDeleteHistory.id.desc())
                    .offset(pageable.getOffset())
                    .limit(pageable.getPageSize())
                    .fetch();

            Long total = queryFactory
                    .select(nodeDeleteHistory.id.countDistinct())
                    .from(nodeDeleteHistory)
                    .join(nodeDeleteHistoryDetail).on(
                            nodeDeleteHistoryDetail.nodeDeleteHistoryId.eq(nodeDeleteHistory.id)
                                    .and(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq(minCode)))
                    .where(base)
                    .fetchOne();
            long totalCount = total != null ? total : 0L;
            return new PageImpl<>(content, pageable, totalCount);
        }

        StringExpression nodeName = new CaseBuilder()
                .when(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("00")).then(nodeFolder.name)
                .when(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("01")).then(nodeModule.name)
                .when(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("02")).then(nodeWorkstream.name)
                .when(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("03")).then(nodeProject.name)
                .when(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("04")).then(nodeInitiative.name)
                .when(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("05")).then(nodeMeasure.name)
                .otherwise("");
        base = base.and(nodeName.containsIgnoreCase(keyword));

        List<NodeDeleteHistoryHeadDto> content = queryFactory
                .select(com.querydsl.core.types.Projections.constructor(
                        NodeDeleteHistoryHeadDto.class,
                        nodeDeleteHistory.id,
                        nodeDeleteHistoryDetail.nodeDeleteTableCode,
                        nodeDeleteHistoryDetail.nodeRefId,
                        nodeDeleteHistory.regDtm,
                        nodeDeleteHistory.regId
                ))
                .from(nodeDeleteHistory)
                .join(nodeDeleteHistoryDetail).on(
                        nodeDeleteHistoryDetail.nodeDeleteHistoryId.eq(nodeDeleteHistory.id)
                                .and(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq(minCode)))
                .leftJoin(nodeFolder).on(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("00")
                        .and(nodeDeleteHistoryDetail.nodeRefId.eq(nodeFolder.id)))
                .leftJoin(nodeModule).on(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("01")
                        .and(nodeDeleteHistoryDetail.nodeRefId.eq(nodeModule.id)))
                .leftJoin(nodeWorkstream).on(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("02")
                        .and(nodeDeleteHistoryDetail.nodeRefId.eq(nodeWorkstream.id)))
                .leftJoin(nodeProject).on(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("03")
                        .and(nodeDeleteHistoryDetail.nodeRefId.eq(nodeProject.id)))
                .leftJoin(nodeInitiative).on(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("04")
                        .and(nodeDeleteHistoryDetail.nodeRefId.eq(nodeInitiative.id)))
                .leftJoin(nodeMeasure).on(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("05")
                        .and(nodeDeleteHistoryDetail.nodeRefId.eq(nodeMeasure.id)))
                .where(base)
                .orderBy(nodeDeleteHistory.regDtm.desc(), nodeDeleteHistory.id.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(nodeDeleteHistory.id.countDistinct())
                .from(nodeDeleteHistory)
                .join(nodeDeleteHistoryDetail).on(
                        nodeDeleteHistoryDetail.nodeDeleteHistoryId.eq(nodeDeleteHistory.id)
                                .and(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq(minCode)))
                .leftJoin(nodeFolder).on(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("00")
                        .and(nodeDeleteHistoryDetail.nodeRefId.eq(nodeFolder.id)))
                .leftJoin(nodeModule).on(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("01")
                        .and(nodeDeleteHistoryDetail.nodeRefId.eq(nodeModule.id)))
                .leftJoin(nodeWorkstream).on(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("02")
                        .and(nodeDeleteHistoryDetail.nodeRefId.eq(nodeWorkstream.id)))
                .leftJoin(nodeProject).on(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("03")
                        .and(nodeDeleteHistoryDetail.nodeRefId.eq(nodeProject.id)))
                .leftJoin(nodeInitiative).on(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("04")
                        .and(nodeDeleteHistoryDetail.nodeRefId.eq(nodeInitiative.id)))
                .leftJoin(nodeMeasure).on(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq("05")
                        .and(nodeDeleteHistoryDetail.nodeRefId.eq(nodeMeasure.id)))
                .where(base)
                .fetchOne();

        long totalCount = total != null ? total : 0L;
        return new PageImpl<>(content, pageable, totalCount);
    }
}
