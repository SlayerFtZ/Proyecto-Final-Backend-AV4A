package com.inventaria.api.summary.infrastructure;

import com.inventaria.api.summary.domain.AlertDto;
import com.inventaria.api.summary.domain.DaySummaryData;
import com.inventaria.api.summary.domain.SummaryResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static com.inventaria.api.shared.pdf.PdfTestSupport.isPdf;
import static com.inventaria.api.shared.pdf.PdfTestSupport.textOf;
import static org.junit.jupiter.api.Assertions.*;

class SummaryPdfRendererImplTest {

    private final SummaryPdfRendererImpl renderer = new SummaryPdfRendererImpl();

    @Test
    void render_fullSummary_showsSalesTextAlertsAndTopSellers() throws Exception {
        DaySummaryData data = new DaySummaryData(5, new BigDecimal("250.00"),
                List.of(), List.of(),
                List.of(new DaySummaryData.TopSellerItem(3, "Agua natural", 20L)));
        List<AlertDto> alerts = List.of(
                new AlertDto("CRITICO", "STOCK_CERO", 1, "Sin stock: Leche", "Stock: 0 (mínimo: 5)"));
        SummaryResponse summary = new SummaryResponse(LocalDateTime.now(), null,
                "Primera línea del resumen\nSegunda línea del resumen", alerts, data);

        byte[] pdf = renderer.render(summary);

        assertTrue(isPdf(pdf));
        String text = textOf(pdf);
        assertTrue(text.contains("Resumen del día"));
        assertTrue(text.contains("Ingresos de hoy"));
        assertTrue(text.contains("$250.00"));
        assertTrue(text.contains("5\n ventas"));
        assertTrue(text.contains("Primera línea del resumen"));
        assertTrue(text.contains("Segunda línea del resumen"));
        assertTrue(text.contains("Alertas (1)"));
        assertTrue(text.contains("Crítico"), "La severidad se muestra como en la app");
        assertTrue(text.contains("Sin stock: Leche"));
        assertTrue(text.contains("Agua natural"));
    }

    @Test
    void render_withoutAlertsNorSales_showsEmptyMessages() throws Exception {
        DaySummaryData data = new DaySummaryData(0, BigDecimal.ZERO, List.of(), List.of(), List.of());
        SummaryResponse summary = new SummaryResponse(LocalDateTime.now(), null, null, List.of(), data);

        byte[] pdf = renderer.render(summary);

        String text = textOf(pdf);
        assertTrue(text.contains("Sin alertas"));
        assertTrue(text.contains("Aún no hay ventas registradas hoy"));
        assertTrue(text.lines().noneMatch(line -> line.trim().equals("Resumen")),
                "Sin texto no se muestra la sección de resumen");
    }
}
