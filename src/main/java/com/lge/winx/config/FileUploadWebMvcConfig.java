package com.lge.winx.config;

import com.lge.winx.config.multipart.FileUploadMethodArgumentResolver;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * 파일 업로드 공통 처리: {@link FileUploadMethodArgumentResolver} 등록.
 * <p>multipart/form-data 또는 application/octet-stream을 @FileUpload MultipartFile로 바인딩.</p>
 */
@Configuration
public class FileUploadWebMvcConfig implements WebMvcConfigurer {

    private final FileUploadMethodArgumentResolver fileUploadMethodArgumentResolver = new FileUploadMethodArgumentResolver();

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(0, fileUploadMethodArgumentResolver);
    }
}
