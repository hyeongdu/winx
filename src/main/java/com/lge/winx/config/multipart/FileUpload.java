package com.lge.winx.config.multipart;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 파일 업로드 파라미터 표시.
 * <p>multipart/form-data의 part 또는 application/octet-stream 본문을 MultipartFile로 바인딩한다.
 * Swagger 등에서 octet-stream으로 보낼 때도 동작하도록 공통 Resolver에서 처리.</p>
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface FileUpload {

    /** multipart 시 part 이름. 기본 "file". */
    String value() default "file";
}
