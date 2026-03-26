package com.lge.winx.biz.measure.measurelog.policy;

/**
 * Measure history capture policy.
 *
 * <p>Implementation guideline:
 * <ol>
 *   <li>Resolve single version per node_measure_id (target: potential/task each independently).</li>
 *   <li>Capture all active rows in same transaction when node_measure is updated.</li>
 *   <li>For version=0, persist is_changed/is_changed_* as false.</li>
 *   <li>For version>0, compare with previous version snapshot and set is_changed flags.</li>
 *   <li>Always write measure_log with ref_history_id + version after history save.</li>
 * </ol>
 */
public interface MeasureHistoryCapturePolicy {

    boolean supports(String targetCode);
}
