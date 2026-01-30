package com.lge.winx.shared.logging;

import org.aspectj.lang.annotation.Pointcut;

/**
 * Logging 패키지 내부 Pointcut 정의
 * */
public class LogPointCuts {
    /**
     * LogTraceAop 어노테이션 class 타켓
     * */
    @Pointcut("@within(com.lge.winx.shared.logging.LogTraceAop)")
    public void withinLogTraceAop() {}

    /**
     * LogTraceAop 어노테이션 method 타켓
     * */
    @Pointcut("@annotation(com.lge.winx.shared.logging.LogTraceAop)")
    public void annotatedWithLogTraceAop() {}

    /**
     * LogTraceAop 어노테이션 method/class 모두 타켓
     * */
    @Pointcut("withinLogTraceAop() || annotatedWithLogTraceAop()")
    public void logTracePointcut() {}

}
