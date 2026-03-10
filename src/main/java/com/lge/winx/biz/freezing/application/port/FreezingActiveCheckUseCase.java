package com.lge.winx.biz.freezing.application.port;

/**
 * 해당 사업(Business)의  Freezing 활성 여부를 판단하는 UseCase.
 *
 * <p> 활성화된 Freezing이 있는지 판단하는 기준 : isActive = true, isPaused = false, startDate <= 현재일시 <= endDate</p>
 *
 * <ul>
 *   <li>{@code true}  — 현재 Freezing 기간 내에 있으므로 데이터 변경이 제한됨</li>
 *   <li>{@code false} — Freezing 기간이 아니므로 데이터 변경이 가능함</li>
 * </ul>
 */
public interface FreezingActiveCheckUseCase {
    boolean isFreezingActive(Long businessId);
}
