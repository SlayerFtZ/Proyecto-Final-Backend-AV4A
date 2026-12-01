package com.inventaria.api.reports.domain;

import com.inventaria.api.reports.infrastructure.ReportQueryRepository;
import com.inventaria.api.shared.error.ExportLimitExceededException;
import com.inventaria.api.shared.pdf.PdfFile;
import com.inventaria.api.shared.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private static final LocalDate DEFAULT_FROM = LocalDate.of(1900, 1, 1);

    /** Tope de filas por PDF; evita armar documentos enormes en memoria. */
    private static final int MAX_EXPORT_ROWS = 5000;

    private final ReportQueryRepository repository;
    private final ReportPdfRenderer pdfRenderer;
    private final CurrentUser currentUser;

    public ReportService(ReportQueryRepository repository,
                         ReportPdfRenderer pdfRenderer,
                         CurrentUser currentUser) {
        this.repository = repository;
        this.pdfRenderer = pdfRenderer;
        this.currentUser = currentUser;
    }

    public List<ProductDetailRow> findProductDetails(int page, int size) {
        return repository.findProductDetails(currentUser.getId(), PageRequest.of(page, size)).getContent();
    }

    public List<SaleDetailRow> findSaleDetails(LocalDate desde, LocalDate hasta, int page, int size) {
        return repository.findSaleDetails(currentUser.getId(), rangeStart(desde), rangeEnd(hasta),
                PageRequest.of(page, size)).getContent();
    }

    public List<LowStockBySupplierRow> findLowStockBySupplier(int page, int size) {
        return repository.findLowStockBySupplier(currentUser.getId(), PageRequest.of(page, size)).getContent();
    }

    public List<TotalByCategoryRow> findTotalByCategory() {
        return repository.findTotalByCategory(currentUser.getId());
    }

    // ── exportación a PDF ───────────────────────────────────────────────────────

    public PdfFile exportLowStockBySupplierPdf() {
        Integer userId = currentUser.getId();
        List<LowStockBySupplierRow> rows = loadForExport(pageable ->
                repository.findLowStockBySupplier(userId, pageable));
        return new PdfFile("stock-bajo-por-proveedor-" + LocalDate.now() + ".pdf",
                pdfRenderer.renderLowStockBySupplier(rows));
    }

    public PdfFile exportSaleDetailsPdf(LocalDate desde, LocalDate hasta) {
        Integer userId = currentUser.getId();
        LocalDateTime start = rangeStart(desde);
        LocalDateTime end = rangeEnd(hasta);
        List<SaleDetailRow> rows = loadForExport(pageable ->
                repository.findSaleDetails(userId, start, end, pageable));
        return new PdfFile("ventas-detalle-" + LocalDate.now() + ".pdf",
                pdfRenderer.renderSaleDetails(rows, desde, hasta));
    }

    public PdfFile exportTotalByCategoryPdf() {
        return new PdfFile("total-por-categoria-" + LocalDate.now() + ".pdf",
                pdfRenderer.renderTotalByCategory(findTotalByCategory()));
    }

    // ── métodos auxiliares privados ─────────────────────────────────────────────

    private LocalDateTime rangeStart(LocalDate desde) {
        return (desde != null ? desde : DEFAULT_FROM).atStartOfDay();
    }

    private LocalDateTime rangeEnd(LocalDate hasta) {
        return (hasta != null ? hasta.plusDays(1) : LocalDate.now().plusDays(1)).atStartOfDay();
    }

    /** Pide una fila de más al tope para detectar si el reporte lo supera, en lugar de truncarlo en silencio. */
    private <T> List<T> loadForExport(Function<Pageable, Page<T>> query) {
        List<T> rows = query.apply(PageRequest.of(0, MAX_EXPORT_ROWS + 1)).getContent();
        if (rows.size() > MAX_EXPORT_ROWS) {
            throw new ExportLimitExceededException(MAX_EXPORT_ROWS);
        }
        return rows;
    }
}
