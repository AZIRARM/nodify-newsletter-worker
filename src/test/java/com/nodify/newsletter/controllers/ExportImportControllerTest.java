package com.nodify.newsletter.controllers;

import com.nodify.newsletter.service.ExportImportService;
import com.nodify.newsletter.controller.ExportImportController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExportImportControllerTest {

    @Mock
    private ExportImportService exportImportService;
    @Mock
    private MultipartFile multipartFile;

    @InjectMocks
    private ExportImportController controller;

    @Test
    void export_returnsJsonFile() throws IOException {
        byte[] data = "{\"users\":[]}".getBytes();
        when(exportImportService.exportAll()).thenReturn(data);

        ResponseEntity<InputStreamResource> response = controller.export();

        assertEquals(200, response.getStatusCode().value());
        assertEquals("attachment; filename=newsletter-backup.json",
                response.getHeaders().getFirst("Content-Disposition"));
        assertNotNull(response.getBody());
    }

    @Test
    void importData_delegatesToServiceAndRedirects() throws IOException {
        when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream("{}".getBytes()));

        String view = controller.importData(multipartFile);

        assertEquals("redirect:/", view);
        verify(exportImportService, times(1)).importAll(any());
    }
}