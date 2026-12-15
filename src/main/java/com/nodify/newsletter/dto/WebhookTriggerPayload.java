package com.nodify.newsletter.dto;

import lombok.Data;

@Data
public class WebhookTriggerPayload {
    private String appName;
    private String date;
    private String contentConfigurationCode;
}