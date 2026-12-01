package com.inventaria.api.reports.domain;

import com.inventaria.api.reports.infrastructure.ReportQueryRepository;
import com.inventaria.api.shared.error.ExportLimitExceededException;
import com.inventaria.api.shared.pdf.PdfFile;
import com.inventaria.api.shared.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock ReportQueryRepository repository;
    @Mock ReportPdfRenderer pdfRenderer;
    @Mock CurrentUser currentUser;

    @InjectMocks ReportService service;

    private static final Integer USER_ID = 1;
    private static final byte[] PDF_BYTES = "%PDF-test".getBytes();

    @BeforeEach
    void setUp() {
        when(currentUser.getId()).thenReturn(USER_ID);
    }

    @Test
    void exportLowStockBySupplierPdf_returnsRenderedPdfWithDatedFilename() {
        LowStockBySupplierRow row = mock(LowStockBySupplierRow.class);
        when(repository.findLowStockBySupplier(eq(USER_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(row)));
        when(pdfRenderer.renderLowStockBySupplier(List.of(row))).thenReturn(PDF_BYTES);

        PdfFile file = service.exportLowStockBySupplierPdf();

        assertEquals("stock-bajo-por-proveedor-" + LocalDate.now() + ".pdf", file.filename());
        assertArrayEquals(PDF_BYTES, file.content());
    }

    @Test
    void exportSaleDetailsPdf_appliesDateRangeAsHalfOpenInterval() {
        when(repository.findSaleDetails(eq(USER_ID), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        when(pdfRenderer.renderSaleDetails(any(), any(), any())).thenReturn(PDF_BYTES);
        LocalDate desde = LocalDate.of(2026, 1, 1);
        LocalDate hasta = LocalDate.of(2026, 1, 31);

        service.exportSaleDetailsPdf(desde, hasta);

        // "hasta" es inclusivo: la consulta llega hasta el inicio del día siguiente.
        verify(repository).findSaleDetails(eq(USER_ID),
                eq(LocalDateTime.of(2026, 1, 1, 0, 0)),
                eq(LocalDateTime.of(2026, 2, 1, 0, 0)),
                any(Pageable.class));
        verify(pdfRenderer).renderSaleDetails(List.of(), desde, hasta);
    }

    @Test
    void exportSaleDetailsPdf_askForOneRowAboveLimit_toDetectOverflow() {
        when(repository.findSaleDetails(eq(USER_ID), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        when(pdfRenderer.renderSaleDetails(any(), any(), any())).thenReturn(PDF_BYTES);

        service.exportSaleDetailsPdf(null, null);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findSaleDetails(eq(USER_ID), any(), any(), pageable.capture());
        assertEquals(0, pageable.getValue().getPageNumber());
        assertEquals(5001, pageable.getValue().getPageSize());
    }

    @Test
    void exportSaleDetailsPdf_overRowLimit_throwsAndDoesNotRender() {
        List<SaleDetailRow> tooMany = Collections.nCopies(5001, mock(SaleDetailRow.class));
        when(repository.findSaleDetails(eq(USER_ID), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(tooMany));

        assertThrows(ExportLimitExceededException.class, () -> service.exportSaleDetailsPdf(null, null));
        verify(pdfRenderer, never()).renderSaleDetails(any(), any(), any());
    }

    @Test
    void exportTotalByCategoryPdf_rendersRowsOfCurrentUser() {
        TotalByCategoryRow row = mock(TotalByCategoryRow.class);
        when(repository.findTotalByCategory(USER_ID)).thenReturn(List.of(row));
        when(pdfRenderer.renderTotalByCategory(List.of(row))).thenReturn(PDF_BYTES);

        PdfFile file = service.exportTotalByCategoryPdf();

        assertEquals("total-por-categoria-" + LocalDate.now() + ".pdf", file.filename());
        assertArrayEquals(PDF_BYTES, file.content());
    }
}
