package com.nodify.newsletter.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.nodify.newsletter.dto.NodifyContent;
import com.nodify.newsletter.dto.WebhookPayload;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;

@Service
public class NodifyClient {

    @Value("${nodify.api.url}")
    private String apiUrl;

    private final RestTemplate restTemplate;
    private final ObjectMapper mapper;

    public NodifyClient() {
        this.restTemplate = new RestTemplate();
        this.mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    private String baseUrl() {
        return apiUrl.endsWith("/") ? apiUrl.substring(0, apiUrl.length() - 1) : apiUrl;
    }

    private String extractHtml(String rawResponse) throws Exception {
        String trimmed = rawResponse.trim();
        if (trimmed.startsWith("{")) {
            var node = mapper.readTree(trimmed);
            for (String field : new String[]{"html", "content", "mainHtml", "payload", "body"}) {
                if (node.hasNonNull(field) && node.get(field).isTextual()) {
                    return node.get(field).asText();
                }
            }
        }
        if (trimmed.startsWith("\"")) {
            return mapper.readValue(trimmed, String.class);
        }
        return rawResponse;
    }

    public WebhookPayload fetchWebhookConfiguration(String contentConfigurationCode) {
        if (contentConfigurationCode == null || contentConfigurationCode.isBlank()) {
            throw new IllegalArgumentException("contentConfigurationCode is required");
        }

        try {
            String encodedCode = UriUtils.encodePathSegment(
                    contentConfigurationCode,
                    StandardCharsets.UTF_8
            );

            String url = baseUrl() + "/contents-node/code/" + encodedCode + "?fillValues=true&payloadOnly=true";

            String response = restTemplate.getForObject(url, String.class);

            if (response == null || response.isBlank()) {
                throw new IllegalStateException("Empty Nodify configuration response");
            }

            WebhookPayload payload = mapper.readValue(response, WebhookPayload.class);

            if (payload.getClientPayload() == null) {
                throw new IllegalStateException("Nodify configuration does not contain clientPayload");
            }

            return payload;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Unable to fetch Nodify configuration: " + e.getMessage(),
                    e
            );
        }
    }

public NodifyContent fetchContent(
        String contentCode,
        String titleFromPayload,
        String subjectFromPayload
) {
    if (contentCode == null || contentCode.isBlank()) {
        throw new IllegalArgumentException("contentCode is required");
    }

    NodifyContent content = new NodifyContent();
    content.setTitle(titleFromPayload != null ? titleFromPayload : "Newsletter");
    content.setSubject(subjectFromPayload != null ? subjectFromPayload : "Newsletter");
    content.setMainHtml("");

    try {
        String encodedCode = UriUtils.encodePathSegment(
                contentCode,
                StandardCharsets.UTF_8
        );

        String htmlUrl = baseUrl()
                + "/contents-node/code/"
                + encodedCode
                + "?fillValues=true&payloadOnly=true";

        String htmlResponse = restTemplate.getForObject(htmlUrl, String.class);

        if (htmlResponse != null && !htmlResponse.isBlank()) {
            content.setMainHtml(extractHtml(htmlResponse));
        }

        String jsonCode = contentCode.replace("HTML-", "JSON-");

        if (!jsonCode.equals(contentCode)) {
            try {
                String encodedJsonCode = UriUtils.encodePathSegment(
                        jsonCode,
                        StandardCharsets.UTF_8
                );

                String jsonUrl = baseUrl()
                        + "/contents-node/code/"
                        + encodedJsonCode
                        + "?fillValues=true&payloadOnly=true";

                String jsonResponse = restTemplate.getForObject(jsonUrl, String.class);

                if (jsonResponse != null && !jsonResponse.isBlank()) {
                    var json = mapper.readTree(jsonResponse);

                    if (json.hasNonNull("title") && titleFromPayload == null) {
                        content.setTitle(json.get("title").asText());
                    }

                    if (json.hasNonNull("subject") && subjectFromPayload == null) {
                        content.setSubject(json.get("subject").asText());
                    }
                }
            } catch (Exception e) {
                System.err.println("Failed to fetch JSON metadata for " + jsonCode + ": " + e.getMessage());
            }
        }

        return content;

    } catch (Exception e) {
        throw new IllegalStateException(
                "Unable to fetch Nodify content: " + e.getMessage(),
                e
        );
    }
}



}
