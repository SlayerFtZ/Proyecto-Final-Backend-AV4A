package com.inventaria.api.summary.presentation;

import com.inventaria.api.shared.pdf.PdfFile;
import com.inventaria.api.summary.domain.SummaryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SummaryController.class)
// Prueba solo el controller y GlobalExceptionHandler; la seguridad (JWT) no aplica aquí.
@AutoConfigureMockMvc(addFilters = false)
class SummaryControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean SummaryService service;

    @Test
    void pdf_returnsPdfAsAttachment() throws Exception {
        byte[] pdf = "%PDF-test".getBytes();
        when(service.exportPdf()).thenReturn(new PdfFile("resumen-del-dia-2026-03-15.pdf", pdf));

        mvc.perform(get("/api/resumen/pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("resumen-del-dia-2026-03-15.pdf")))
                .andExpect(content().bytes(pdf));
    }
}
