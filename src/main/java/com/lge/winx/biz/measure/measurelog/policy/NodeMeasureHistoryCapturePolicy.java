package com.lge.winx.biz.measure.measurelog.policy;

/**
 * Node measure history capture policy.
 *
 * <p>Version policy:
 * <ul>
 *   <li>version++ only when IL2+ and any trigger fields changed.</li>
 *   <li>Otherwise save history with version=null.</li>
 * </ul>
 */
public interface NodeMeasureHistoryCapturePolicy {

    boolean isVersionTriggerField(String fieldName);
}
