package com.lge.winx.account.access.application.port;

import com.lge.winx.account.access.application.dto.CreateUserAuthorityCommand;
import com.lge.winx.account.access.application.dto.UpdateUserAuthorityCommand;
import com.lge.winx.account.access.application.dto.UserAuthorityDetailDto;
import com.lge.winx.account.access.api.dto.UserAuthorityExcelUploadResponse;
import org.springframework.web.multipart.MultipartFile;

public interface SystemUserAuthorityCommandUseCase {

    /**
     * 특정 사업에 사용자 권한을 등록한다.
     * system_user_authority 기준으로 기존 권한 존재 여부를 먼저 확인한 뒤,
     * 필요하면 IAM 기준 사용자 정보를 사용해 LGUser/system_user를 생성하고 권한을 저장한다.
     *
     * @param businessId 권한을 등록할 대상 사업 ID
     * @param command 등록할 사용자 이메일, 역할 코드, 비고 정보
     * @return 등록 후 사용자/사업/권한 상세 정보
     */
    UserAuthorityDetailDto createUserAuthority(Long businessId, CreateUserAuthorityCommand command);

    /**
     * 특정 사업에 이미 등록된 사용자 권한 정보를 수정한다.
     * 주로 역할 코드와 비고를 변경하며, 변경 결과는 system_user_authority와 IAM 이력 테이블에 반영된다.
     *
     * @param businessId 권한이 속한 사업 ID
     * @param userId 수정 대상 사용자 ID
     * @param command 변경할 역할 코드, 비고 정보
     * @return 수정 후 사용자/사업/권한 상세 정보
     */
    UserAuthorityDetailDto updateUserAuthority(Long businessId, Long userId, UpdateUserAuthorityCommand command);

    /**
     * 특정 사업에 등록된 사용자 권한을 삭제한다.
     * 실제 물리 삭제가 아니라 system_user_authority의 사용 여부를 비활성화하는 방식으로 처리한다.
     *
     * @param businessId 권한이 속한 사업 ID
     * @param userId 삭제 대상 사용자 ID
     */
    void deleteUserAuthority(Long businessId, Long userId);

    /**
     * 관리자 전용 사용자 권한 엑셀 업로드를 처리한다.
     * 엑셀 row의 사업명을 기준으로 사업을 찾아 row별 권한 등록 로직을 수행한다.
     *
     * @param file 업로드할 사용자 권한 엑셀 파일
     * @return 전체 요청 건수, 처리 건수, 제외 건수 및 제외 사유
     */
    UserAuthorityExcelUploadResponse uploadAdminUserAuthoritiesExcel(MultipartFile file);

    /**
     * 특정 사업 전용 사용자 권한 엑셀 업로드를 처리한다.
     * path의 사업 ID와 row의 사업명이 일치하는 데이터만 대상으로 권한 등록 로직을 수행한다.
     *
     * @param businessId 업로드 대상 사업 ID
     * @param file 업로드할 사용자 권한 엑셀 파일
     * @return 전체 요청 건수, 처리 건수, 제외 건수 및 제외 사유
     */
    UserAuthorityExcelUploadResponse uploadBusinessUserAuthoritiesExcel(Long businessId, MultipartFile file);
}
