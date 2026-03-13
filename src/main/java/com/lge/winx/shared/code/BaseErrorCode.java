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
    UNAUTHORIZED(14, "?몄쬆 ?뺣낫媛 ?놁뒿?덈떎.", HttpStatus.UNAUTHORIZED),
    ACCESS_DENIED(15, "?붿껌 ?먯썝?????沅뚰븳???놁뒿?덈떎.", HttpStatus.FORBIDDEN),
    AUTHZ_USER_BUSINESS_ROLE_INVALID(16, "沅뚰븳 ?뺤콉 ?곗씠???ㅻ쪟", HttpStatus.INTERNAL_SERVER_ERROR),
    AUTHZ_FUNCTION_ROLE_INVALID(17, "沅뚰븳 ?뺤콉 ?곗씠???ㅻ쪟", HttpStatus.INTERNAL_SERVER_ERROR),
    AUTHZ_FUNCTION_POLICY_MISSING(18, "沅뚰븳 ?뺤콉 ?곗씠???ㅻ쪟", HttpStatus.INTERNAL_SERVER_ERROR),
    AUTHZ_MEASURE_BUSINESS_INVALID(19, "沅뚰븳 ?뺤콉 ?곗씠???ㅻ쪟", HttpStatus.INTERNAL_SERVER_ERROR),
    ATTACHMENT_FILE_REQUIRED(20, "첨부파일이 필요합니다.", HttpStatus.BAD_REQUEST),
    ATTACHMENT_UNSUPPORTED_EXTENSION(21, "허용하지 않는 파일 확장자입니다.", HttpStatus.BAD_REQUEST),
    ATTACHMENT_FILE_SIZE_EXCEEDED(22, "첨부파일 크기 제한을 초과했습니다.", HttpStatus.BAD_REQUEST),
    ATTACHMENT_UNSUPPORTED_CONTENT_TYPE(23, "허용하지 않는 파일 형식입니다.", HttpStatus.BAD_REQUEST),
    ATTACHMENT_SIGNATURE_MISMATCH(24, "파일 확장자와 실제 파일 형식이 일치하지 않습니다.", HttpStatus.BAD_REQUEST),
    ATTACHMENT_FILE_READ_FAILED(25, "첨부파일을 읽는 중 오류가 발생했습니다.", HttpStatus.BAD_REQUEST),
    // 100 ?뺣몢
    MEASURE_EXIST(101, "以묐났?섎뒗 Measure Name ?낅땲?? ", HttpStatus.CONFLICT),
    MEASURE_NOT_FOUND(102, "Measure ?뺣낫瑜?李얠쓣 ???놁뒿?덈떎. ", HttpStatus.NOT_FOUND),
    MEASURE_LEVEL_INVALID(103, "Measure ?덈꺼???뺤씤?댁＜?몄슂.", HttpStatus.BAD_REQUEST),
    POTENTIAL_NOT_EXISTS(104, "Potential ?뺣낫媛 ?놁뒿?덈떎.", HttpStatus.BAD_REQUEST),
    SUBMISSION_CONFLICT(105, "?깅줉??Submission???덉뒿?덈떎.", HttpStatus.CONFLICT),
    SUBMISSION_TASK_POTENTIAL(106, "Task ?먮뒗 Potential??蹂寃쎈릺?덉뒿?덈떎. ?ㅼ떆 ?뺤씤?댁＜?몄슂.", HttpStatus.CONFLICT),
    SUBMISSION_EXSITS(107, "?대? ?쒖텧??Measure?낅땲??", HttpStatus.CONFLICT),
    MEASURE_STATUS_INVALID(108, "Measure ?곹깭瑜??뺤씤?댁＜?몄슂.", HttpStatus.BAD_REQUEST),
    SUBMISSION_FREEZING(109, "Freezing 湲곌컙?먮뒗 ?쒖텧?????놁뒿?덈떎.", HttpStatus.BAD_REQUEST),
    SUBMISSION_DEADLINE_EXCEEDED(110, "?쒖텧 留덇컧?쇱씠 吏?ъ뒿?덈떎.", HttpStatus.BAD_REQUEST),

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

    // 200 Lookup (?뱁쁽 ?룸쾲??
    LOOKUP_DUPLICATE_NAME(216, "?대? ?ъ슜 以묒씤 ?쒓?紐낆엯?덈떎.", HttpStatus.CONFLICT),
    LOOKUP_DUPLICATE_NAME_EN(217, "?대? ?ъ슜 以묒씤 ?곷Ц紐낆엯?덈떎.", HttpStatus.CONFLICT),
    LOOKUP_NOT_FOUND(218, "Lookup ?뺣낫瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.NOT_FOUND),
    LOOKUP_ACCOUNT_PARENT_REQUIRED(219, "?먯떇 怨꾩젙? parentCode媛 ?꾩닔?낅땲??", HttpStatus.BAD_REQUEST),

    // 200 ?쒖뒪??濡쒓렇
    SYSLOG_INVALID_PARAM(220, "?쒖뒪??濡쒓렇 ?먮윭", HttpStatus.BAD_REQUEST),

    // 300 ?섎퉰
    NODE_BUSINESS_NOT_FOUND(301, "BUSINESS ?뺣낫瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.NOT_FOUND),
    NODE_INITIATIVE_NOT_FOUND(302, "INITIATIVE ?뺣낫瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.NOT_FOUND),
    NODE_PARENT_NOT_FOUND(303, "?곸쐞 ?몃뱶 ?뺣낫瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_UNAUTHORIZED(304, "?몃뱶 ?앹꽦 沅뚰븳???놁뒿?덈떎.", HttpStatus.FORBIDDEN),
    NODE_CREATE_INVALID_STAFFING(305, "?대떦???뺣낫媛 ?꾨씫?섏뿀?듬땲??", HttpStatus.BAD_REQUEST),
    NODE_CREATE_DUPLICATE_STAFFING(306, "?대떦?먮뒗 以묐났?????놁뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_INVALID_PARENT(307, "?곸쐞 ?몃뱶 ??낆씠 ?щ컮瑜댁? ?딆뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_UNSUPPORTED_TYPE(308, "吏?먰븯吏 ?딅뒗 ?몃뱶 ??낆엯?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_USER_NOT_FOUND(309, "?ъ슜???뺣낫瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_BUSINESS_MISMATCH(310, "?ъ뾽 ?뺣낫媛 ?쇱튂?섏? ?딆뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_UPDATE_UNAUTHORIZED(311, "?몃뱶 ?섏젙 沅뚰븳???놁뒿?덈떎.", HttpStatus.FORBIDDEN),
    NODE_UPDATE_NOT_FOUND(312, "?몃뱶 ?뺣낫瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.NOT_FOUND),
    NODE_UPDATE_DUPLICATE_NAME(313, "?대떦 ?곸쐞 ?몃뱶???숈씪???대쫫???덉뒿?덈떎.", HttpStatus.CONFLICT),
    NODE_UPDATE_BUSINESS_MISMATCH(314, "?ъ뾽 ?뺣낫媛 ?쇱튂?섏? ?딆뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_UPDATE_UNSUPPORTED_TYPE(315, "吏?먰븯吏 ?딅뒗 ?몃뱶 ??낆엯?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_DELETE_UNAUTHORIZED(316, "?몃뱶 ??젣 沅뚰븳???놁뒿?덈떎.", HttpStatus.FORBIDDEN),
    NODE_DELETE_NOT_FOUND(317, "??젣???몃뱶瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.NOT_FOUND),
    NODE_DELETE_BUSINESS_MISMATCH(318, "??젣 ??곸쓽 ?ъ뾽 ?뺣낫媛 ?쇱튂?섏? ?딆뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_DELETE_UNSUPPORTED_TYPE(319, "??젣瑜?吏?먰븯吏 ?딅뒗 ?몃뱶 ??낆엯?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_DELETE_ALREADY_DELETED(320, "?대? ??젣???몃뱶?낅땲??", HttpStatus.BAD_REQUEST),
    NODE_DELETE_HAS_MEASURE(321, "?섏쐞???쒖꽦 Measure媛 ?덉뼱 ??젣?????놁뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_RESTORE_UNAUTHORIZED(322, "?몃뱶 蹂듦뎄 沅뚰븳???놁뒿?덈떎.", HttpStatus.FORBIDDEN),
    NODE_RESTORE_NOT_FOUND(323, "蹂듦뎄???몃뱶瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.NOT_FOUND),
    NODE_RESTORE_BUSINESS_MISMATCH(324, "蹂듦뎄 ??곸쓽 ?ъ뾽 ?뺣낫媛 ?쇱튂?섏? ?딆뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_RESTORE_UNSUPPORTED_TYPE(325, "蹂듦뎄瑜?吏?먰븯吏 ?딅뒗 ?몃뱶 ??낆엯?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_UNAUTHORIZED(326, "?몃뱶 ?대룞 沅뚰븳???놁뒿?덈떎.", HttpStatus.FORBIDDEN),
    NODE_MOVE_SOURCE_NOT_FOUND(327, "?대룞???몃뱶瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.NOT_FOUND),
    NODE_MOVE_TARGET_NOT_FOUND(328, "?대룞 ???遺紐??몃뱶瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.NOT_FOUND),
    NODE_MOVE_BUSINESS_MISMATCH(329, "?대룞 ??곸쓽 ?ъ뾽 ?뺣낫媛 ?쇱튂?섏? ?딆뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_UNSUPPORTED_TYPE(330, "?대룞??吏?먰븯吏 ?딅뒗 ?몃뱶 ??낆엯?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_INVALID_PARENT_TYPE(331, "?대룞 ???遺紐???낆씠 ?щ컮瑜댁? ?딆뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_DUPLICATE_NAME(332, "?대룞 ???遺紐??꾨옒 ?숈씪???대쫫???대? 議댁옱?⑸땲??", HttpStatus.CONFLICT),
    NODE_MOVE_INACTIVE_SOURCE(333, "鍮꾪솢???몃뱶???대룞?????놁뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_INACTIVE_TARGET(334, "鍮꾪솢??遺紐??몃뱶濡??대룞?????놁뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_TMP_NOT_ALLOWED(335, "?꾩떆 ?몃뱶(is_tmp=true)???대룞?????놁뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_MOVE_USER_NOT_FOUND(336, "?대룞 ?붿껌 ?ъ슜???뺣낫瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.BAD_REQUEST),
    NODE_CREATE_DUPLICATE_NAME(337, "以묐났???ъ뾽紐낆엯?덈떎.", HttpStatus.CONFLICT),

    // 400 ?먯?
    NODE_MEASURE_NOT_FOUND(401, "MEASURE ?뺣낫瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.NOT_FOUND),
    MODULE_TARGET_NOT_FOUND(402, "MODULE TARGET ?뺣낫瑜?李얠쓣 ???놁뒿?덈떎.", HttpStatus.NOT_FOUND),

    ;

    private final int code;
    private final String value;
    private final HttpStatus httpStatus;
}
