package com.lge.winx.common.enums;

/**
 * 파일을 성격 단위로 구분하기 위한 그룹입니다.
 *
 * <p>현재 첨부 정책은 이미지와 문서만 구분하면 충분하므로 2개 그룹만 사용합니다.
 */
public enum FileTypeGroup {
    /** 이미지 파일 그룹 */
    IMAGE,

    /** 문서 파일 그룹 */
    DOCUMENT,

    /** 서버 내부 생성 데이터 파일 그룹 */
    DATA
}
