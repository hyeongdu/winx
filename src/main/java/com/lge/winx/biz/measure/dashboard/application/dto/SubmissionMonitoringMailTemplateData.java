package com.lge.winx.biz.measure.dashboard.application.dto;

import lombok.Getter;

@Getter
public class SubmissionMonitoringMailTemplateData {

    private final String subject;
    private final String content;
    private final String link;

    public SubmissionMonitoringMailTemplateData(String subject, String content, String link) {
        this.subject = subject;
        this.content = content;
        this.link = link;
    }
}
