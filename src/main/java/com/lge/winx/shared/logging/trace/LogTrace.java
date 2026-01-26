package com.lge.winx.shared.logging.trace;

public interface LogTrace {

    TraceStatus begin(String message);
    TraceStatus begin(String message, boolean printLogParam);
    void  end(TraceStatus status);
    void exception(TraceStatus status, Exception e);
    String getTraceId();
    boolean hasTraceId();
    void removeTraceId();
    String getTraceStatusLog();
    String getTraceStatusLog(String message);
}
