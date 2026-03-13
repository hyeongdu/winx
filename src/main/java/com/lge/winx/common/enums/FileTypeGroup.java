package com.lge.winx.common.enums;

/**
 * 파일을 큰 성격 단위로 구분하기 위한 그룹입니다.
 *
 * <p>현재 첨부 정책은 이미지와 문서만 구분하면 충분해서 2가지만 두고 있습니다.
 * 첨부 타입별 허용 확장자를 묶거나, 화면에서 파일 종류를 안내할 때 함께 사용할 수 있습니다.
 */
public enum FileTypeGroup {
    /** 이미지 파일 그룹 */
    IMAGE,

    /** 문서 파일 그룹 */
    DOCUMENT
}