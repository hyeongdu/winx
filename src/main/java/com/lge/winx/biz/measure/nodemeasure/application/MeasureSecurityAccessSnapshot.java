package com.lge.winx.biz.measure.nodemeasure.application;

/** Measure 보안·열람 가능 평가 결과 ({@link MeasureSecurityAccessEvaluator} 공통 반환). */
public record MeasureSecurityAccessSnapshot(boolean secure, boolean viewerHasReadPermission) {}
