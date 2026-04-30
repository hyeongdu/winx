package com.lge.winx.shared.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum BaseErrorCode {

    // 0 -100 공통
    SUCCESS(0, "성공", HttpStatus.OK),
    ETC_ERROR(1, "기타 에러", HttpStatus.INTERNAL_SERVER_ERROR),
    ERROR_ID_INVALID(11, "아이디가 올바르지 않습니다.", HttpStatus.UNAUTHORIZED),
    INVALID_REQUEST(12, "요청 데이터를 확인해 주세요.", HttpStatus.BAD_REQUEST),
    INVALID_ORDER_BY(13, "정렬 데이터를 확인해 주세요.", HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(14, "인증 정보가 없습니다.", HttpStatus.UNAUTHORIZED),
    ACCESS_DENIED(15, "요청 자원에 대한 권한이 없습니다.", HttpStatus.FORBIDDEN),
    AUTHZ_USER_BUSINESS_ROLE_INVALID(16, "권한 정책 데이터 오류", HttpStatus.INTERNAL_SERVER_ERROR),
    AUTHZ_FUNCTION_ROLE_INVALID(17, "권한 정책 데이터 오류", HttpStatus.INTERNAL_SERVER_ERROR),
    AUTHZ_FUNCTION_POLICY_MISSING(18, "권한 정책 데이터 오류", HttpStatus.INTERNAL_SERVER_ERROR),
    AUTHZ_MEASURE_BUSINESS_INVALID(19, "권한 정책 데이터 오류", HttpStatus.INTERNAL_SERVER_ERROR),
    ATTACHMENT_FILE_REQUIRED(20, "첨부파일이 필요합니다.", HttpStatus.BAD_REQUEST),
    ATTACHMENT_UNSUPPORTED_EXTENSION(21, "허용하지 않는 파일 확장자입니다.", HttpStatus.BAD_REQUEST),
    ATTACHMENT_FILE_SIZE_EXCEEDED(22, "첨부파일 크기 제한을 초과했습니다.", HttpStatus.BAD_REQUEST),
    ATTACHMENT_UNSUPPORTED_CONTENT_TYPE(23, "허용하지 않는 파일 형식입니다.", HttpStatus.BAD_REQUEST),
    ATTACHMENT_SIGNATURE_MISMATCH(24, "파일 확장자와 실제 파일 형식이 일치하지 않습니다.", HttpStatus.BAD_REQUEST),
    ATTACHMENT_FILE_READ_FAILED(25, "첨부파일을 읽는 중 오류가 발생했습니다.", HttpStatus.BAD_REQUEST),
    ATTACHMENT_TYPE_CODE_INVALID(26, "유효하지 않은 첨부 타입 코드입니다.", HttpStatus.BAD_REQUEST),
    ATTACHMENT_INVALID_PATH(27, "유효하지 않은 첨부파일 경로입니다.", HttpStatus.INTERNAL_SERVER_ERROR),
    ATTACHMENT_FILE_NOT_FOUND(28, "첨부파일을 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    ATTACHMENT_INVALID_JSON(29, "생성된 JSON 파일 형식이 올바르지 않습니다.", HttpStatus.BAD_REQUEST),
    METHOD_NOT_ALLOWED(30, "지원하지 않는 HTTP 메서드입니다.", HttpStatus.METHOD_NOT_ALLOWED),
    UNSUPPORTED_MEDIA_TYPE(31, "지원하지 않는 미디어 타입입니다.", HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    UNSUPPORTED_LOGIN_PROCESS(32, "지원하지 않는 로그인 프로세스입니다.", HttpStatus.UNSUPPORTED_MEDIA_TYPE),


    // 100 형두
    MEASURE_EXIST(101, "중복되는 Measure Name 입니다. ", HttpStatus.CONFLICT),
    MEASURE_NOT_FOUND(102, "Measure 정보를 찾을 수 없습니다. ", HttpStatus.NOT_FOUND),
    MEASURE_LEVEL_INVALID(103, "Measure 레벨을 확인해주세요.", HttpStatus.BAD_REQUEST),
    POTENTIAL_NOT_EXISTS(104, "Potential 정보가 없습니다.", HttpStatus.BAD_REQUEST),
    SUBMISSION_CONFLICT(105, "등록된 Submission이 있습니다.", HttpStatus.CONFLICT),
    SUBMISSION_TASK_POTENTIAL(106, "Task 또는 Potential이 변경되었습니다. 다시 확인해주세요.", HttpStatus.CONFLICT),
    SUBMISSION_EXSITS(107, "이미 제출된 Measure입니다.", HttpStatus.CONFLICT),
    MEASURE_STATUS_INVALID(108, "Measure 상태를 확인해주세요.", HttpStatus.BAD_REQUEST),
    SUBMISSION_FREEZING(109, "Freezing 기간에는 제출할 수 없습니다.", HttpStatus.BAD_REQUEST),
    SUBMISSION_DEADLINE_EXCEEDED(110, "제출 마감일이 지났습니다.", HttpStatus.BAD_REQUEST),
    POTENTIAL_ACCOUNT_CODE_INVALID(111, "사용할 수 없는 Measure Account Code입니다.", HttpStatus.BAD_REQUEST),
    POTENTIAL_ACCOUNT_CODE_DUPLICATE(115, "동일한 Measure Account Code가 중복되었습니다.", HttpStatus.BAD_REQUEST),
    EXCHANGE_RATE_YEAR_NOT_FOUND(112, "해당 연도의 환율 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    MEASURE_ACCOUNT_CODE_REQUIRED(113, "Measure Account Code가 등록되지 않았습니다.", HttpStatus.INTERNAL_SERVER_ERROR),
    MEASURE_DELETED(114, "삭제된 메저입니다.", HttpStatus.NOT_FOUND),
    MEASURE_EDIT_ACCESS_DENIED(116, "메저 수정 권한이 없습니다.", HttpStatus.FORBIDDEN),
    TASK_PLAN_TRACKING_ID_ORDER_INVALID(117, "신규 Task No.는 기존 최대 No.보다 작을 수 없습니다.", HttpStatus.BAD_REQUEST),

    // 200 승현
    APPROVAL_MEASURE_NOT_FOUND(201, "승인 대상 measure 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    APPROVAL_APPROVER_REQUIRED(202, "승인자 staffing 정보가 필요합니다.", HttpStatus.BAD_REQUEST),
    APPROVAL_NOT_IN_REQUEST_STATUS(203, "승인할 수 없는 건이 포함되어 있습니다.", HttpStatus.BAD_REQUEST),
    APPROVAL_MEASURE_INACTIVE_OR_LEVEL_MISMATCH(204, "승인할 수 없는 건이 포함되어 있습니다.", HttpStatus.BAD_REQUEST),
    APPROVAL_UNAUTHORIZED_APPROVER(205, "승인 권한이 없습니다.", HttpStatus.FORBIDDEN),
    APPROVAL_NOT_FOUND(206, "승인 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    APPROVAL_REQUEST_LEVEL_STAGE_MISMATCH(207, "승인 요청 레벨과 measure의 단계가 일치하지 않습니다.", HttpStatus.BAD_REQUEST),
    APPROVAL_DUPLICATE_REQUEST(208, "이미 진행 중인 승인 요청이 있습니다.", HttpStatus.BAD_REQUEST),
    APPROVAL_ALREADY_DECIDED(209, "이미 처리된 승인 건입니다.", HttpStatus.BAD_REQUEST),
    APPROVAL_LEVEL_UP_ELIGIBILITY_NOT_MET(210, "레벨 상승에 필요한 정보값이 충족되지 않았습니다.", HttpStatus.BAD_REQUEST),
    APPROVAL_UNAUTHORIZED_REQUESTER(211, "승인 요청 권한이 없습니다. Measure Owner 또는 해당 사업 PMO만 요청할 수 있습니다.",
            HttpStatus.FORBIDDEN),
    APPROVAL_BUSINESS_ACCESS_DENIED(212, "해당 비즈니스에 대한 조회 권한이 없습니다.", HttpStatus.FORBIDDEN),
    APPROVAL_DROP_NOT_ALLOWED_FOR_LEVEL(213, "DROP 요청할 수 없는 단계입니다.", HttpStatus.BAD_REQUEST),
    APPROVAL_OWNER_TRANSFER_NOT_ALLOWED_FOR_LEVEL(214, "권한 이관 요청할 수 없는 단계입니다.", HttpStatus.BAD_REQUEST),
    APPROVAL_PROCESS_FAILURE(215, "승인 처리 중 실패하여 롤백되었습니다.", HttpStatus.BAD_REQUEST),

    // 200 Lookup (승현 뒷번호)
    LOOKUP_DUPLICATE_NAME(216, "이미 사용 중인 한글명입니다.", HttpStatus.CONFLICT),
    LOOKUP_DUPLICATE_NAME_EN(217, "이미 사용 중인 영문명입니다.", HttpStatus.CONFLICT),
    LOOKUP_NOT_FOUND(218, "Lookup 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    LOOKUP_ACCOUNT_PARENT_REQUIRED(219, "자식 계정은 parentCode가 필수입니다.", HttpStatus.BAD_REQUEST),

    // 200 시스템 로그
    SYSLOG_INVALID_PARAM(220, "시스템 로그 에러", HttpStatus.BAD_REQUEST),
    /** Measure 임시저장 등: 사업 기준 활성 Lookup·Legal Entity 코드가 아닐 때 */
    MEASURE_SAVE_LOOKUP_CODE_INACTIVE_OR_DISALLOWED(221,
            "비활성이거나 해당 사업에서 사용할 수 없는 코드입니다.", HttpStatus.BAD_REQUEST),

    // 300 수빈
    NODE_BUSINESS_NOT_FOUND(301, "BUSINESS 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    NODE_INITIATIVE_NOT_FOUND(302, "INITIATIVE 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    NODE_PARENT_NOT_FOUND(303, "상위 노드 정보를 찾을 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_UNAUTHORIZED(304, "노드 생성 권한이 없습니다.", HttpStatus.FORBIDDEN),
    NODE_INVALID_STAFFING(305, "담당자 정보가 누락되었습니다.", HttpStatus.BAD_REQUEST),
    NODE_DUPLICATE_STAFFING(306, "담당자는 중복될 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_INVALID_PARENT(307, "상위 노드 타입이 올바르지 않습니다.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_UNSUPPORTED_TYPE(308, "지원하지 않는 노드 타입입니다.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_USER_NOT_FOUND(309, "사용자 정보를 찾을 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_BUSINESS_MISMATCH(310, "사업 정보가 일치하지 않습니다.", HttpStatus.BAD_REQUEST),
    NODE_UPDATE_UNAUTHORIZED(311, "노드 수정 권한이 없습니다.", HttpStatus.FORBIDDEN),
    NODE_UPDATE_NOT_FOUND(312, "노드 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    NODE_UPDATE_BUSINESS_MISMATCH(314, "사업 정보가 일치하지 않습니다.", HttpStatus.BAD_REQUEST),
    NODE_UPDATE_UNSUPPORTED_TYPE(315, "지원하지 않는 노드 타입입니다.", HttpStatus.BAD_REQUEST),
    NODE_DELETE_UNAUTHORIZED(316, "노드 삭제 권한이 없습니다.", HttpStatus.FORBIDDEN),
    NODE_DELETE_NOT_FOUND(317, "삭제할 노드를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    NODE_DELETE_BUSINESS_MISMATCH(318, "삭제 대상의 사업 정보가 일치하지 않습니다.", HttpStatus.BAD_REQUEST),
    NODE_DELETE_UNSUPPORTED_TYPE(319, "삭제를 지원하지 않는 노드 타입입니다.", HttpStatus.BAD_REQUEST),
    NODE_DELETE_ALREADY_DELETED(320, "이미 삭제된 노드입니다.", HttpStatus.BAD_REQUEST),
    NODE_DELETE_HAS_MEASURE(321, "하위에 활성 Measure가 있어 삭제할 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_RESTORE_UNAUTHORIZED(322, "노드 복구 권한이 없습니다.", HttpStatus.FORBIDDEN),
    NODE_RESTORE_NOT_FOUND(323, "복구할 노드를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    NODE_RESTORE_BUSINESS_MISMATCH(324, "복구 대상의 사업 정보가 일치하지 않습니다.", HttpStatus.BAD_REQUEST),
    NODE_RESTORE_UNSUPPORTED_TYPE(325, "복구를 지원하지 않는 노드 타입입니다.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_UNAUTHORIZED(326, "노드 이동 권한이 없습니다.", HttpStatus.FORBIDDEN),
    NODE_MOVE_SOURCE_NOT_FOUND(327, "이동할 노드를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    NODE_MOVE_TARGET_NOT_FOUND(328, "이동 대상 부모 노드를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    NODE_MOVE_BUSINESS_MISMATCH(329, "이동 대상의 사업 정보가 일치하지 않습니다.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_UNSUPPORTED_TYPE(330, "이동을 지원하지 않는 노드 타입입니다.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_INVALID_PARENT_TYPE(331, "이동 대상 부모 타입이 올바르지 않습니다.", HttpStatus.BAD_REQUEST),
    NODE_RESTORE_PARENT_HISTORY_REQUIRED(332, "복구할 노드의 부모 삭제 이력이 필요합니다.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_INACTIVE_SOURCE(333, "비활성 노드는 이동할 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_INACTIVE_TARGET(334, "비활성 부모 노드로 이동할 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_TMP_NOT_ALLOWED(335, "임시 노드(is_tmp=true)는 이동할 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_USER_NOT_FOUND(336, "이동 요청 사용자 정보를 찾을 수 없습니다.", HttpStatus.BAD_REQUEST),

    BUSINESS_DUPLICATE_NAME(337, "중복된 사업명입니다.", HttpStatus.CONFLICT),
    FAQ_CATEGORY_DUPLICATE_NAME(338, "중복된 FAQ 카테고리명입니다.", HttpStatus.CONFLICT),
    FAQ_CATEGORY_NOT_FOUND(339, "FAQ 카테고리 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    FAQ_NOT_FOUND(340, "FAQ 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    FAQ_CATEGORY_CODE_GENERATION_FAILED(341, "FAQ 카테고리 코드 생성에 실패했습니다.", HttpStatus.CONFLICT),
    FAQ_ADMIN_USER_NOT_FOUND(342, "FAQ 관리자 사용자 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    USER_INFORMATION_INVALID_EMAIL_FORMAT(343, "User Information 이메일 형식이 올바르지 않습니다.", HttpStatus.BAD_REQUEST),
    USER_INFORMATION_ROLE_CODE_INVALID(344, "User Information roleCode 값이 올바르지 않습니다.", HttpStatus.BAD_REQUEST),
    USER_INFORMATION_IAM_USER_NOT_FOUND(345, "IAM 사용자 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    USER_INFORMATION_IAM_ORGANIZATION_NOT_FOUND(346, "IAM 조직 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    USER_INFORMATION_DEPARTMENT_MAPPING_NOT_FOUND(347, "Department 코드 매핑 정보를 찾을 수 없습니다.", HttpStatus.BAD_REQUEST),
    USER_INFORMATION_LEGAL_ENTITY_MAPPING_NOT_FOUND(348, "Legal Entity 코드 매핑 정보를 찾을 수 없습니다.", HttpStatus.BAD_REQUEST),
    USER_INFORMATION_POSITION_MAPPING_NOT_FOUND(349, "Position 코드 매핑 정보를 찾을 수 없습니다.", HttpStatus.BAD_REQUEST),
    USER_INFORMATION_DUPLICATE_AUTHORITY_MAPPING(350, "중복된 User Authority 데이터가 존재합니다.", HttpStatus.CONFLICT),
    USER_INFORMATION_IAM_ORGANIZATION_ID_INVALID(351, "IAM 조직 ID 형식이 올바르지 않습니다.", HttpStatus.BAD_REQUEST),
    USER_INFORMATION_ALREADY_EXISTS(352, "이미 등록된 사용자 권한입니다.", HttpStatus.CONFLICT),
    // 노드 관련 예외 추가
    NODE_UPDATE_ALREADY_DELETED(353, "이미 삭제(비활성화)된 노드입니다.", HttpStatus.BAD_REQUEST),
    NODE_UPDATE_TMP_DENIED(354, "임시 노드는 수정할 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_DELETE_TMP_DENIED(355, "임시 노드는 삭제할 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_DUPLICATE_NAME(356, "이미 사용 중인 이름입니다.", HttpStatus.CONFLICT),
    NODE_STAFFING_CANDIDATE_NOT_ELIGIBLE(357, "해당 역할에 배정할 수 없는 사용자입니다.", HttpStatus.BAD_REQUEST),
    MEASURE_ANNUAL_FORECAST_SOURCE_NOT_FOUND(358, "저장할 forecast 원천 데이터가 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_RESTORE_HISTORY_INCONSISTENT(359, "복구 이력이 일치하지 않습니다.", HttpStatus.CONFLICT),
    NODE_PERMANENT_DELETE_NOT_FOUND(360, "영구삭제할 노드 이력을 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    NODE_PERMANENT_DELETE_BUSINESS_MISMATCH(361, "영구삭제 대상의 사업 정보가 일치하지 않습니다.", HttpStatus.BAD_REQUEST),
    NODE_PERMANENT_DELETE_HAS_UNRESOLVED_CHILD_HISTORY(362, "하위 노드에 미복구 삭제 이력이 있어 영구삭제할 수 없습니다. 하위 노드를 먼저 영구삭제하세요.", HttpStatus.BAD_REQUEST),
    NODE_PERMANENT_DELETE_ALREADY_RESTORED(363, "이미 복구된 노드 이력입니다.", HttpStatus.BAD_REQUEST),
    NODE_STAFFING_UPDATE_NOT_ALLOWED_WHEN_INHERITED(364, "권한 상속 중인 노드는 담당자를 직접 수정할 수 없습니다.", HttpStatus.BAD_REQUEST),

    // 400 원준
    NODE_MEASURE_NOT_FOUND(401, "MEASURE 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    MODULE_TARGET_NOT_FOUND(402, "MODULE TARGET 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),

    MODULE_TARGET_DUPLICATE(403, "이미 동일한 Module Target이 존재합니다.", HttpStatus.CONFLICT),
    MAIL_RECIPIENT_EMAIL_NOT_FOUND(404, "수신자 이메일을 찾을 수 없습니다.", HttpStatus.BAD_REQUEST),

    ARCHIVING_NOT_FOUND(405, "아카이빙 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),

    ;

    private final int code;
    private final String value;
    private final HttpStatus httpStatus;
}
