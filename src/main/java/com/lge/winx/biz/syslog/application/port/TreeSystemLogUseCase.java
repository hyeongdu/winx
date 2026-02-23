package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.biz.syslog.application.enums.tree.SysLogTreeDetailKindCode;
import com.lge.winx.biz.syslog.application.enums.tree.SysLogTreeNodeTypeCode;

/**
 * Tree 노드 생성·삭제·수정 시스템 로그 저장 UseCase.
 * kind에 따라 내부에서 CREATE/DELETE/UPDATE 분기 후 저장한다.
 */
public interface TreeSystemLogUseCase {

    void save(SysLogTreeDetailKindCode kind, SysLogTreeNodeTypeCode nodeType, String nodeName,
              String regId, Long nodeBusinessId, Long nodeMeasureId);
}
