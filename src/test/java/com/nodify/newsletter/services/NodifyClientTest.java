package com.nodify.newsletter.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nodify.newsletter.dto.NodifyContent;
import com.nodify.newsletter.dto.WebhookPayload;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.nodify.newsletter.service.NodifyClient;

@ExtendWith(MockitoExtension.class)
class NodifyClientTest {

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private NodifyClient nodifyClient;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(nodifyClient, "apiUrl", "http://api.test");
        ReflectionTestUtils.setField(nodifyClient, "restTemplate", restTemplate);
    }

    @Test
    void fetchWebhookConfiguration_whenCodeBlank_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> nodifyClient.fetchWebhookConfiguration(""));
        assertThrows(IllegalArgumentException.class, () -> nodifyClient.fetchWebhookConfiguration(null));
    }

    @Test
    void fetchWebhookConfiguration_whenValidResponse_returnsPayload() {
        String json = "{\"clientPayload\":{\"contentCode\":\"HTML-1\",\"title\":\"T\",\"subject\":\"S\"}}";
        when(restTemplate.getForObject(anyString(), eq(String.class))).thenReturn(json);

        WebhookPayload payload = nodifyClient.fetchWebhookConfiguration("CODE-1");

        assertNotNull(payload);
        assertNotNull(payload.getClientPayload());
        assertEquals("HTML-1", payload.getClientPayload().getContentCode());
    }

    @Test
    void fetchWebhookConfiguration_whenEmptyResponse_throwsException() {
        when(restTemplate.getForObject(anyString(), eq(String.class))).thenReturn("");

        assertThrows(IllegalStateException.class, () -> nodifyClient.fetchWebhookConfiguration("CODE-1"));
    }

    @Test
    void fetchWebhookConfiguration_whenNoClientPayload_throwsException() {
        when(restTemplate.getForObject(anyString(), eq(String.class))).thenReturn("{}");

        assertThrows(IllegalStateException.class, () -> nodifyClient.fetchWebhookConfiguration("CODE-1"));
    }

    @Test
    void fetchContent_whenCodeBlank_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> nodifyClient.fetchContent("", null, null));
        assertThrows(IllegalArgumentException.class, () -> nodifyClient.fetchContent(null, null, null));
    }

    @Test
    void fetchContent_withHtmlResponse_returnsContent() {
        when(restTemplate.getForObject(anyString(), eq(String.class))).thenReturn("<p>Hello</p>");

        NodifyContent content = nodifyClient.fetchContent("HTML-1", "Title", "Subject");

        assertEquals("Title", content.getTitle());
        assertEquals("Subject", content.getSubject());
        assertEquals("<p>Hello</p>", content.getMainHtml());
    }

    @Test
    void fetchContent_withJsonResponse_extractsHtmlField() {
        when(restTemplate.getForObject(anyString(), eq(String.class))).thenReturn("{\"html\":\"<p>JSON</p>\"}");

        NodifyContent content = nodifyClient.fetchContent("HTML-1", null, null);

        assertEquals("<p>JSON</p>", content.getMainHtml());
    }

    @Test
    void fetchContent_withQuotedJsonResponse_extractsString() {
        when(restTemplate.getForObject(anyString(), eq(String.class))).thenReturn("\"<p>Quoted</p>\"");

        NodifyContent content = nodifyClient.fetchContent("HTML-1", null, null);

        assertEquals("<p>Quoted</p>", content.getMainHtml());
    }

    @Test
    void fetchContent_withJsonMetadata_fillsTitleAndSubject() {
        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn("<p>Hello</p>")
                .thenReturn("{\"title\":\"JsonTitle\",\"subject\":\"JsonSubject\"}");

        NodifyContent content = nodifyClient.fetchContent("HTML-1", null, null);

        assertEquals("JsonTitle", content.getTitle());
        assertEquals("JsonSubject", content.getSubject());
    }

    @Test
    void fetchContent_whenPayloadTitleProvided_doesNotOverrideWithJson() {
        when(restTemplate.getForObject(anyString(), eq(String.class)))
                .thenReturn("<p>Hello</p>")
                .thenReturn("{\"title\":\"JsonTitle\",\"subject\":\"JsonSubject\"}");

        NodifyContent content = nodifyClient.fetchContent("HTML-1", "PayloadTitle", "PayloadSubject");

        assertEquals("PayloadTitle", content.getTitle());
        assertEquals("PayloadSubject", content.getSubject());
    }
}