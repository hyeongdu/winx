package com.lge.winx.config.multipart;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartRequest;


/**
 * {@link FileUpload}가 붙은 MultipartFile 파라미터를 처리.
 * <p>multipart/form-data → 해당 part의 MultipartFile.
 * application/octet-stream → 본문 전체를 ByteArrayMultipartFile로 감싸서 반환.</p>
 */
public class FileUploadMethodArgumentResolver implements HandlerMethodArgumentResolver {

    private static final String DEFAULT_FILENAME = "upload";

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType() == MultipartFile.class
                && parameter.hasParameterAnnotation(FileUpload.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) throws Exception {
        FileUpload ann = parameter.getParameterAnnotation(FileUpload.class);
        String partName = ann != null && ann.value() != null && !ann.value().isBlank() ? ann.value() : "file";

        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        if (request == null) {
            throw new IllegalStateException("HttpServletRequest not available");
        }

        String contentType = request.getContentType();
        if (contentType != null && contentType.toLowerCase().startsWith(MediaType.MULTIPART_FORM_DATA_VALUE)) {
            if (request instanceof MultipartRequest multipartRequest) {
                MultipartFile part = multipartRequest.getFile(partName);
                if (part != null && !part.isEmpty()) {
                    return part;
                }
            }
            throw new IllegalArgumentException("file is required (multipart part '" + partName + "')");
        }

        if (contentType != null && contentType.toLowerCase().startsWith(MediaType.APPLICATION_OCTET_STREAM_VALUE)) {
            byte[] body = StreamUtils.copyToByteArray(request.getInputStream());
            if (body.length > 0) {
                return new ByteArrayMultipartFile(partName, DEFAULT_FILENAME, contentType, body);
            }
            throw new IllegalArgumentException("file is required (request body as application/octet-stream)");
        }

        throw new IllegalArgumentException("file is required (Content-Type: multipart/form-data or application/octet-stream)");
    }
}
