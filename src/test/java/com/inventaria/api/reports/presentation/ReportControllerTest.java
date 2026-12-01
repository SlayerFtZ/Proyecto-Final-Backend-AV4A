package com.inventaria.api.reports.presentation;

import com.inventaria.api.reports.domain.ReportService;
import com.inventaria.api.shared.error.ExportLimitExceededException;
import com.inventaria.api.shared.pdf.PdfFile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReportController.class)
// Prueba solo el controller y GlobalExceptionHandler; la seguridad (JWT) no aplica aquí.
@AutoConfigureMockMvc(addFilters = false)
class ReportControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean ReportService service;

    private static final byte[] PDF_BYTES = "%PDF-test".getBytes();

    @Test
    void lowStockPdf_returnsPdfAsAttachment() throws Exception {
        when(service.exportLowStockBySupplierPdf())
                .thenReturn(new PdfFile("stock-bajo-por-proveedor-2026-03-15.pdf", PDF_BYTES));

        mvc.perform(get("/api/reportes/stock-bajo-por-proveedor/pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.allOf(
                                org.hamcrest.Matchers.startsWith("attachment"),
                                org.hamcrest.Matchers.containsString("stock-bajo-por-proveedor-2026-03-15.pdf"))))
                .andExpect(content().bytes(PDF_BYTES));
    }

    @Test
    void saleDetailsPdf_passesDateRangeToService() throws Exception {
        when(service.exportSaleDetailsPdf(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)))
                .thenReturn(new PdfFile("ventas-detalle.pdf", PDF_BYTES));

        mvc.perform(get("/api/reportes/ventas-detalle/pdf")
                        .param("desde", "2026-03-01")
                        .param("hasta", "2026-03-31"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        verify(service).exportSaleDetailsPdf(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31));
    }

    @Test
    void saleDetailsPdf_overLimit_returns422WithApiError() throws Exception {
        when(service.exportSaleDetailsPdf(null, null)).thenThrow(new ExportLimitExceededException(5000));

        mvc.perform(get("/api/reportes/ventas-detalle/pdf"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("EXPORTACION_EXCEDIDA"));
    }

    @Test
    void saleDetailsPdf_errorWhenClientOnlyAcceptsPdf_stillReturnsApiError() throws Exception {
        // La app puede pedir "Accept: application/pdf"; el error debe llegar igualmente como JSON.
        when(service.exportSaleDetailsPdf(null, null)).thenThrow(new ExportLimitExceededException(5000));

        mvc.perform(get("/api/reportes/ventas-detalle/pdf").accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("EXPORTACION_EXCEDIDA"));
    }

    @Test
    void totalByCategoryPdf_returnsPdf() throws Exception {
        when(service.exportTotalByCategoryPdf()).thenReturn(new PdfFile("total-por-categoria.pdf", PDF_BYTES));

        mvc.perform(get("/api/reportes/total-por-categoria/pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
    }
}
