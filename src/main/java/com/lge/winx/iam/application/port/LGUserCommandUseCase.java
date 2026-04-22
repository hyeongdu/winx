package com.lge.winx.iam.application.port;

import com.lge.winx.iam.application.dto.LGUserSaveCommand;
import com.lge.winx.iam.persistence.entity.LGUser;

public interface LGUserCommandUseCase {

    /**
     * IAM 연동용 LGUser 데이터를 저장한다.
     * 현재는 account.access 등 다른 패키지에서 persistence port를 직접 호출하지 않도록
     * application 계층에서 저장 책임을 감싸는 용도로 사용한다.
     * 시스템 코드, 기본 사용 여부, 전송 플래그, 저장 시각 등 공통값은
     * 구현 서비스에서 내부 정책으로 세팅한다.
     *
     * @param command 저장할 LGUser 데이터
     * @return 저장된 LGUser 엔티티
     */
    LGUser save(LGUserSaveCommand command);
}
