package com.lge.winx.shared.logging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lge.winx.shared.logging.trace.LogTrace;
import com.lge.winx.shared.logging.trace.TraceStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

/**
 * LogTraceAop 어노테이션 추적 로그 AOP
 * */

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class LogTraceAspect {
    private final LogTrace logTrace;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Around("com.lge.winx.shared.logging.LogPointCuts.logTracePointcut()")
    public Object execute(ProceedingJoinPoint joinPoint) throws Throwable { // advice 로직

        // 시그니쳐 정보
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        // 어노테이션 레벨 체크 후 적용
        LogTraceAop logTraceAop = checkAopTag(joinPoint, method, LogTraceAop.class);

        // start와 end를 이어주는 정보
        TraceStatus status = null;
        try {
            // 해당 메소드의 parameter 정보
            Object[] args = joinPoint.getArgs();
            String message = joinPoint.getSignature().toShortString();
            // param print 유무
            boolean printLogParam = logTraceAop.printParam();

            // param print 요구 시,
            if (printLogParam) {
                try {
                    status = logTrace.begin(message, true);
                    // 파라미터 정보 출력
                    printParam(args, signature, message);
                } catch (Exception e) {
                    log.info("{} ====> error : {}", logTrace.getTraceStatusLog(), e.getMessage());
                }
            } else {// param print 요구 안함
                status = logTrace.begin(message);
            }
            //비즈니스 로직 호출
            Object result = joinPoint.proceed();
            logTrace.end(status);
            return result;
        } catch (Exception e) {
            logTrace.exception(status, e);
            throw e;
        }
    }

    //parameter 정보 출력
    private void printParam(Object[] args, MethodSignature signature, String message) {
        String[] parameterNames = signature.getParameterNames();
        StringBuilder paramLog = new StringBuilder();
        for (int i = 0; i < parameterNames.length; i++) {
            paramLog.append(parameterNames[i]).append("=");
            try {
                paramLog.append(objectMapper.writeValueAsString(args[i]));
            } catch (Exception e) {
                paramLog.append("[error]");
            }
            if (i < parameterNames.length - 1) {
                paramLog.append(", ");
            }
        }
        log.info("{} ====> parameter : {}", logTrace.getTraceStatusLog(message), paramLog.toString());
    }


    // 1. @LogTraceAop 어노테이션이 "METHOD" 레벨일 경우, 메소드 정보를 가져온다.
    // 2. class에 어노테이션이 붙었을 경우, 클래스 정보를 가져온다.
    private LogTraceAop checkAopTag(ProceedingJoinPoint joinPoint, Method method, Class<LogTraceAop> logTraceAopClass) {
        LogTraceAop logTraceAop = method.getAnnotation(LogTraceAop.class);

        // 클레스에 어노테이션이 붙었을 경우,
        if (logTraceAop == null) {
            Class<?> targetClass = joinPoint.getTarget().getClass();
            logTraceAop = targetClass.getAnnotation(LogTraceAop.class);
        }

        return logTraceAop;
    }

}

