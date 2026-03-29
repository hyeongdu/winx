package com.lge.winx.biz.measure.nodemeasure.application.component;

/**
 * IL1 Potential Plan 계정 중복 검사용 입력 (코드·이름 원문; 정규화는 {@link MeasureIntermediateAccountValidator}에서 수행).
 */
public record PotentialPlanAccountCheckRow(String accountCode, String accountName) {}
