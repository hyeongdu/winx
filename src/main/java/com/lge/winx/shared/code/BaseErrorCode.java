package com.lge.winx.shared.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum BaseErrorCode {

    // 0 -100 怨듯넻
    SUCCESS(0, "?깃났", HttpStatus.OK),
    ETC_ERROR(1, "湲고? ?먮윭", HttpStatus.INTERNAL_SERVER_ERROR),
    ERROR_ID_PASSWORD_INVALID(11, "?꾩씠???먮뒗 鍮꾨?踰덊샇媛 ?щ컮瑜댁? ?딆뒿?덈떎.", HttpStatus.UNAUTHORIZED),
    INVALID_REQUEST(12, "?붿껌 ?곗씠?곕? ?뺤씤??二쇱꽭??", HttpStatus.BAD_REQUEST),
    INVALID_ORDER_BY(13, "?뺣젹 ?곗씠?곕? ?뺤씤??二쇱꽭??", HttpStatus.BAD_REQUEST),

    // 100 ?뺣몢
    MEASURE_EXIST(101, "以묐났?섎뒗 Measure Name ?낅땲?? ", HttpStatus.CONFLICT),
    MEASURE_NOT_FOUND(102, "Measure ?뺣낫瑜?李얠쓣 ???놁뒿?덈떎. ", HttpStatus.NOT_FOUND),
    MEASURE_STATUS_INVALID(103, "Measure ?곹깭瑜??뺤씤?댁＜?몄슂.", HttpStatus.BAD_REQUEST),

    // 200 ?뱁쁽 
    APPROVAL_MEASURE_NOT_FOUND(201, "?뱀씤 ???measure ?뺣낫瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.NOT_FOUND),
    APPROVAL_APPROVER_REQUIRED(202, "?뱀씤??staffing ?뺣낫媛 ?꾩슂?⑸땲??", HttpStatus.BAD_REQUEST),
    APPROVAL_NOT_IN_REQUEST_STATUS(203, "?뱀씤?????녿뒗 嫄댁씠 ?ы븿?섏뼱 ?덉뒿?덈떎.", HttpStatus.BAD_REQUEST),
    APPROVAL_MEASURE_INACTIVE_OR_LEVEL_MISMATCH(204, "?뱀씤?????녿뒗 嫄댁씠 ?ы븿?섏뼱 ?덉뒿?덈떎.", HttpStatus.BAD_REQUEST),
    APPROVAL_UNAUTHORIZED_APPROVER(205, "?뱀씤 沅뚰븳???놁뒿?덈떎.", HttpStatus.FORBIDDEN),
    APPROVAL_NOT_FOUND(206, "?뱀씤 ?뺣낫瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.NOT_FOUND),
    APPROVAL_REQUEST_LEVEL_STAGE_MISMATCH(207, "?뱀씤 ?붿껌 ?덈꺼怨?measure???④퀎媛 ?쇱튂?섏? ?딆뒿?덈떎.", HttpStatus.BAD_REQUEST),
    APPROVAL_DUPLICATE_REQUEST(208, "?대? 吏꾪뻾 以묒씤 ?뱀씤 ?붿껌???덉뒿?덈떎.", HttpStatus.BAD_REQUEST),
    APPROVAL_ALREADY_DECIDED(209, "?대? 泥섎━???뱀씤 嫄댁엯?덈떎.", HttpStatus.BAD_REQUEST),
    APPROVAL_LEVEL_UP_ELIGIBILITY_NOT_MET(210, "?덈꺼 ?곸듅???꾩슂???뺣낫媛믪씠 異⑹”?섏? ?딆븯?듬땲??", HttpStatus.BAD_REQUEST),
    APPROVAL_UNAUTHORIZED_REQUESTER(211, "?뱀씤 ?붿껌 沅뚰븳???놁뒿?덈떎. Measure Owner ?먮뒗 ?대떦 ?ъ뾽 PMO留??붿껌?????덉뒿?덈떎.",
            HttpStatus.FORBIDDEN),
    APPROVAL_BUSINESS_ACCESS_DENIED(212, "?대떦 鍮꾩쫰?덉뒪?????議고쉶 沅뚰븳???놁뒿?덈떎.", HttpStatus.FORBIDDEN),
    APPROVAL_DROP_NOT_ALLOWED_FOR_LEVEL(213, "DROP ?붿껌?????녿뒗 ?④퀎?낅땲??", HttpStatus.BAD_REQUEST),
    APPROVAL_OWNER_TRANSFER_NOT_ALLOWED_FOR_LEVEL(214, "沅뚰븳 ?닿? ?붿껌?????녿뒗 ?④퀎?낅땲??", HttpStatus.BAD_REQUEST),
    APPROVAL_PROCESS_FAILURE(215, "?뱀씤 泥섎━ 以??ㅽ뙣?섏뿬 濡ㅻ갚?섏뿀?듬땲??", HttpStatus.BAD_REQUEST),

    // 200 Lookup (승현 뒷번호)
    LOOKUP_DUPLICATE_NAME(216, "이미 사용 중인 한글명입니다.", HttpStatus.CONFLICT),
    LOOKUP_DUPLICATE_NAME_EN(217, "이미 사용 중인 영문명입니다.", HttpStatus.CONFLICT),
    LOOKUP_NOT_FOUND(218, "Lookup 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    LOOKUP_ACCOUNT_PARENT_REQUIRED(219, "자식 계정은 parentCode가 필수입니다.", HttpStatus.BAD_REQUEST),

    // 200 시스템 로그
    SYSLOG_INVALID_PARAM(220, "시스템 로그 에러", HttpStatus.BAD_REQUEST),

    // 300 수빈
    NODE_BUSINESS_NOT_FOUND(301, "BUSINESS 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    NODE_INITIATIVE_NOT_FOUND(302, "INITIATIVE 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    NODE_PARENT_NOT_FOUND(303, "상위 노드 정보를 찾을 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_UNAUTHORIZED(304, "노드 생성 권한이 없습니다.", HttpStatus.FORBIDDEN),
    NODE_CREATE_INVALID_STAFFING(305, "담당자 정보가 누락되었습니다.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_DUPLICATE_STAFFING(306, "담당자는 중복될 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_INVALID_PARENT(307, "상위 노드 타입이 올바르지 않습니다.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_UNSUPPORTED_TYPE(308, "지원하지 않는 노드 타입입니다.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_USER_NOT_FOUND(309, "사용자 정보를 찾을 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_BUSINESS_MISMATCH(310, "사업 정보가 일치하지 않습니다.", HttpStatus.BAD_REQUEST),
    NODE_UPDATE_UNAUTHORIZED(311, "노드 수정 권한이 없습니다.", HttpStatus.FORBIDDEN),
    NODE_UPDATE_NOT_FOUND(312, "노드 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    NODE_UPDATE_DUPLICATE_NAME(313, "해당 상위 노드에 동일한 이름이 있습니다.", HttpStatus.CONFLICT),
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
    NODE_MOVE_DUPLICATE_NAME(332, "이동 대상 부모 아래 동일한 이름이 이미 존재합니다.", HttpStatus.CONFLICT),
    NODE_MOVE_INACTIVE_SOURCE(333, "비활성 노드는 이동할 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_INACTIVE_TARGET(334, "비활성 부모 노드로 이동할 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_TMP_NOT_ALLOWED(335, "임시 노드(is_tmp=true)는 이동할 수 없습니다.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_USER_NOT_FOUND(336, "이동 요청 사용자 정보를 찾을 수 없습니다.", HttpStatus.BAD_REQUEST),

    // 400 원준
    NODE_MEASURE_NOT_FOUND(401, "MEASURE 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),

    ;

    private final int code;
    private final String value;
    private final HttpStatus httpStatus;
}
