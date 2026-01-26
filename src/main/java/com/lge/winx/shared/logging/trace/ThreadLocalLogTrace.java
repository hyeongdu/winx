package com.lge.winx.shared.logging.trace;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ThreadLocalLogTrace implements LogTrace {

    private static final String START_PREFIX = "-->";
    private static final String COMPLETE_PREFIX = "<--";
    private static final String EX_PREFIX = "<X-";

    private static final ThreadLocal<TraceId> traceIdHolder = new ThreadLocal<>();

    private static String addSpace(String prefix, int level) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < level; i++) {
            sb.append((i == level - 1) ? "|" + prefix : "|   ");
        }
        return sb.toString();
    }

    @Override
    public TraceStatus begin(String message) {
        return  begin( message, false);
    }

    public TraceStatus begin(String message, boolean printLog) {
        syncTraceId();
        TraceId traceId = traceIdHolder.get();
        Long startTimeMs = System.currentTimeMillis();
        if(!printLog) {
            log.info("[{}] {}{}", traceId.getId(), addSpace(START_PREFIX, traceId.getLevel()), message);
        }
        return new TraceStatus(traceId, startTimeMs, message);
    }


    @Override
    public void end(TraceStatus status) {
        complete(status, null);
    }

    @Override
    public void exception(TraceStatus status, Exception e) {
        complete(status, e);
    }

    @Override
    public String getTraceId() {
        if (traceIdHolder.get() != null) {
            return "[" + traceIdHolder.get().getId() + "]";
        } else {
            return "";
        }
    }

    @Override
    public boolean hasTraceId() {
        return traceIdHolder.get() != null;
    }

    @Override
    public void removeTraceId() {
        traceIdHolder.remove();
    }

    @Override
    public String getTraceStatusLog() {
        return getTraceStatusLog("");
    }


    public String getTraceStatusLog(String message) {
        if (traceIdHolder.get() != null) {
            TraceId traceId = traceIdHolder.get();
            return " [" + traceId.getId() +"] " + addSpace(START_PREFIX, traceId.getLevel()) + message;
        } else {
            return "";
        }
    }

    private void complete(TraceStatus status, Exception e) {
        Long stopTimeMs = System.currentTimeMillis();
        long resultTimeMs = stopTimeMs - status.getStartTimeMs();
        TraceId traceId = status.getTraceId();
        if (e == null) {
            log.info("[{}] {}{} time={}ms", traceId.getId(), addSpace(COMPLETE_PREFIX, traceId.getLevel()), status.getMessage(), resultTimeMs);
        } else {
            log.info("[{}] {}{} time={}ms ex={}", traceId.getId(), addSpace(EX_PREFIX, traceId.getLevel()), status.getMessage(), resultTimeMs, e.toString());
        }

        releaseTraceId();
    }

    private void syncTraceId() {
        TraceId traceId = traceIdHolder.get();
        if (traceId == null) {
            traceIdHolder.set(new TraceId());
        } else {
            traceIdHolder.set(traceId.createNextId());
        }
    }

    private void releaseTraceId() {
        TraceId traceId = traceIdHolder.get();
        if (traceId.isFirstLevel()) {
            traceIdHolder.remove();//destroy
        } else {
            traceIdHolder.set(traceId.createPreviousId());
        }
    }
}
