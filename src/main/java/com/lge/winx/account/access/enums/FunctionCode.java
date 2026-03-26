package com.lge.winx.account.access.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import java.util.Optional;

@Getter
@RequiredArgsConstructor
public enum FunctionCode {

    BUSINESS_CARD_VIEW("001", "View Business Card"),
    BUSINESS_CARD_CREATE("002", "Create Business Card"),
    BUSINESS_CARD_EDIT("003", "Edit Business Card"),
    CROSS_BUSINESS_FX_EDIT("004", "Edit Cross-Business FX"),
    CROSS_BUSINESS_FX_VIEW("005", "View Cross-Business FX"),
    BUSINESS_FX_EDIT("006", "Edit Business FX"),
    BUSINESS_FX_VIEW("007", "View Business FX"),
    DASHBOARD_VIEW("008", "View Dashboard"),
    ALARM_VIEW("009", "View Alarm"),
    MEASURE_LIST_VIEW("010", "View Measure List"),
    MEASURE_LIST_CREATE("011", "Create Measure List"),
    MEASURE_LIST_CLOSE("012", "Close Measure List"),
    MEASURE_LIST_DROP("013", "Drop Measure List"),
    MEASURE_PROCESS_VIEW("014", "View Measure Process"),
    MEASURE_PROCESS_EDIT("015", "Edit Measure Process"),
    MEASURE_LEVEL_APPROVAL_REQUEST("016", "Request Measure Level Approval"),
    MEASURE_LEVEL_APPROVAL_REQUEST_CANCEL("017", "Cancel Measure Level Approval Request"),
    MEASURE_DROP_REQUEST("018", "Request Measure Drop"),
    MEASURE_DROP_REQUEST_CANCEL("019", "Cancel Measure Drop Request"),
    MEASURE_UPDATE_ACT_FC_VIEW("020", "View Measure Update (Act/Fc)"),
    MEASURE_UPDATE_ACT_FC_EDIT("021", "Edit Measure Update (Act/Fc)"),
    MEASURE_HISTORY_VIEW("022", "View Measure History"),
    MONTHLY_SUBMISSION_VIEW("023", "View Monthly Submission"),
    MONTHLY_SUBMISSION_EDIT("024", "Edit Monthly Submission"),
    SUBMISSION_MONITORING_VIEW("025", "View Submission Monitoring"),
    SUBMISSION_MONITORING_EXCEL_DOWNLOAD("026", "Download Submission Monitoring Excel"),
    SUBMISSION_MONITORING_SEND_MAIL("027", "Send Submission Monitoring Mail"),
    MEASURE_REPORT_DOWNLOAD_SAVE_FAVORITE("028", "Save Measure Report Download Favorite"),
    MEASURE_REPORT_DOWNLOAD_VIEW("029", "View Measure Report Download"),
    MEASURE_REPORT_DOWNLOAD_VIEW_FAVORITE("030", "View Measure Report Download Favorites"),
    MEASURE_REPORT_DOWNLOAD_EXCEL_DOWNLOAD("031", "Download Measure Report Excel"),
    COST_STRUCTURE_VIEW("032", "View Cost Structure"),
    COST_STRUCTURE_EXCEL_DOWNLOAD("033", "Download Cost Structure Excel"),
    MY_APPROVALS_VIEW("034", "View My Approvals"),
    MY_APPROVALS_EXCEL_DOWNLOAD("035", "Download My Approvals Excel"),
    LEVEL_UP_APPROVE("036", "Approve Level Up"),
    LEVEL_UP_REVIEW("037", "Review Level Up"),
    LEVEL_UP_APPROVAL_CANCEL("038", "Cancel Level Up Approval"),
    AUTHORITY_TRANSFER_APPROVE("039", "Approve Authority Transfer"),
    AUTHORITY_TRANSFER_REVIEW("040", "Review Authority Transfer"),
    AUTHORITY_TRANSFER_REQUEST_CANCEL("041", "Cancel Authority Transfer Request"),
    DROP_APPROVE("042", "Approve Drop"),
    DROP_REVIEW("043", "Review Drop"),
    USER_INFORMATION_VIEW("044", "View User Information"),
    USER_INFORMATION_EDIT("045", "Edit User Information"),
    USER_INFORMATION_EXCEL_DOWNLOAD("046", "Download User Information Excel"),
    USER_INFORMATION_EXCEL_UPLOAD("047", "Upload User Information Excel"),
    SYSTEM_LOG_VIEW("048", "View System Log"),
    SYSTEM_LOG_EXCEL_DOWNLOAD("049", "Download System Log Excel"),
    ARCHIVING_CREATE("050", "Create Archiving"),
    ARCHIVING_LIST_VIEW("051", "View Archiving List"),
    ARCHIVING_VIEW("052", "View Archiving"),
    DEADLINE_SCHEDULE_VIEW("053", "View Deadline Schedule"),
    DEADLINE_SCHEDULE_EDIT("054", "Edit Deadline Schedule"),
    FREEZING_SETTING_VIEW("055", "View Freezing Setting"),
    FREEZING_SETTING_EDIT("056", "Edit Freezing Setting"),
    MASS_UPLOAD_UPLOAD("057", "Upload Mass Upload"),
    CROSS_BUSINESS_LOOKUP_TABLE_VIEW("058", "View Cross-Business Lookup Table"),
    CROSS_BUSINESS_LOOKUP_TABLE_EDIT("059", "Edit Cross-Business Lookup Table"),
    BUSINESS_LOOKUP_TABLE_VIEW("060", "View Business Lookup Table"),
    BUSINESS_LOOKUP_TABLE_EDIT("061", "Edit Business Lookup Table"),
    TARGET_UPLOAD_EDIT("062", "Edit Target Upload"),
    TARGET_UPLOAD_VIEW("063", "View Target Upload"),
    TARGET_UPLOAD_EXCEL_DOWNLOAD("064", "Download Target Upload Excel"),
    NOTICE_EDIT("065", "Edit Notice"),
    NOTICE_VIEW("066", "View Notice"),
    FAVORITE_EDIT("067", "Edit Favorite"),
    FAVORITE_VIEW("068", "View Favorite"),
    FAQ_EDIT("069", "Edit FAQ"),
    FAQ_VIEW("070", "View FAQ"),
    NODE_TREE_RENAME_NODE("071", "Rename Node Tree Node"),
    NODE_TREE_EDIT_STAFFING("072", "Edit Node Tree Staffing"),
    NODE_TREE_DELETE("073", "Delete Node Tree Node"),
    NODE_TREE_CREATE("074", "Create Node Tree Node"),
    NODE_TREE_DELETE_HISTORY_VIEW("075", "View Node Tree Delete History"),
    NODE_TREE_DELETE_RESTORE("076", "Restore Deleted Node Tree Node"),
    NODE_TREE_NODE_VIEW("077", "View Node Tree Node"),
    USER_INFORMATION_ADD("078", "Add User Information"),
    ;

    private final String code;
    private final String description;

    public static Optional<FunctionCode> fromName(String functionName) {
        if (functionName == null || functionName.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(FunctionCode.valueOf(functionName.trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
