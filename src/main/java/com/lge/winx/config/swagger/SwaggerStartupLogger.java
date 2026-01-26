package com.lge.winx.config.swagger;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile({ "local", "dev" })
public class SwaggerStartupLogger {

    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${server.servlet.context-path}")
    private String contextPath;

    @EventListener(ApplicationReadyEvent.class)
    public void logSwaggerUrl() {
        String normalizedBase = baseUrl != null ? baseUrl.trim() : "";
        if (normalizedBase.isEmpty()) {
            log.warn("[Swagger] base URL is empty; skip swagger URL logging.");
            return;
        }
        if (normalizedBase.endsWith("/")) {
            normalizedBase = normalizedBase.substring(0, normalizedBase.length() - 1);
        }

        String ctx = contextPath != null ? contextPath.trim() : "";
        if (!ctx.isEmpty() && !ctx.startsWith("/")) {
            ctx = "/" + ctx;
        }
        if (ctx.endsWith("/")) {
            ctx = ctx.substring(0, ctx.length() - 1);
        }

        String url = normalizedBase + ctx + "/swagger-ui/index.html";
        log.info("\n ================================================================================= \n " +
                         "[Swagger] {} \n" +
                 "=================================================================================", url);
    }
}
