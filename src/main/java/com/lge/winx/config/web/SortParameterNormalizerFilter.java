package com.lge.winx.config.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * sort 파라미터가 JSON 배열 형태로 오는 경우(e.g. ["sortOrder,asc"]) Spring Pageable이
 * 프로퍼티로 해석하지 못하는 문제를 방지하기 위해, 단일 문자열 형태(sortOrder,asc)로 정규화한다.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class SortParameterNormalizerFilter extends OncePerRequestFilter {

    private static final String SORT_PARAM = "sort";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String rawSort = request.getParameter(SORT_PARAM);
        if (rawSort == null || !rawSort.trim().startsWith("[")) {
            filterChain.doFilter(request, response);
            return;
        }
        filterChain.doFilter(new SortNormalizedRequest(request, rawSort), response);
    }

    private static class SortNormalizedRequest extends HttpServletRequestWrapper {

        private final Map<String, String[]> parameterMap = new HashMap<>();

        SortNormalizedRequest(HttpServletRequest request, String rawSort) {
            super(request);
            request.getParameterMap().forEach((key, values) -> {
                if (SORT_PARAM.equals(key)) {
                    try {
                        String[] parsed = OBJECT_MAPPER.readValue(rawSort, String[].class);
                        parameterMap.put(key, parsed);
                    } catch (JsonProcessingException e) {
                        parameterMap.put(key, values);
                    }
                } else {
                    parameterMap.put(key, values);
                }
            });
        }

        @Override
        public String getParameter(String name) {
            String[] values = parameterMap.get(name);
            if (values == null || values.length == 0) return null;
            return values[0];
        }

        @Override
        public String[] getParameterValues(String name) {
            return parameterMap.get(name);
        }

        @Override
        public Map<String, String[]> getParameterMap() {
            return Collections.unmodifiableMap(parameterMap);
        }
    }
}
