package com.inventaria.api.summary.infrastructure;

import com.inventaria.api.shared.pdf.PdfBuilder;
import com.inventaria.api.shared.pdf.PdfBuilder.Column;
import com.inventaria.api.shared.pdf.PdfBuilder.Tone;
import com.inventaria.api.summary.domain.AlertDto;
import com.inventaria.api.summary.domain.DaySummaryData;
import com.inventaria.api.summary.domain.SummaryPdfRenderer;
import com.inventaria.api.summary.domain.SummaryResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SummaryPdfRendererImpl implements SummaryPdfRenderer {

    @Override
    public byte[] render(SummaryResponse summary) {
        DaySummaryData data = summary.data();

        PdfBuilder pdf = PdfBuilder.a4("Resumen del día")
                .title("Resumen del día")
                .subtitle("Generado: " + PdfBuilder.dateTime(summary.generatedAt()))
                .heroCard("Ingresos de hoy", PdfBuilder.money(data.totalRevenue()),
                        String.valueOf(data.totalSalesToday()),
                        PdfBuilder.plural(data.totalSalesToday(), "venta", "ventas"));

        if (summary.text() != null && !summary.text().isBlank()) {
            pdf.section("Resumen").textCard(summary.text());
        }

        addAlerts(pdf, summary.alerts());
        addTopSellers(pdf, data.topSellers());
        return pdf.build();
    }

    // ── métodos auxiliares privados ─────────────────────────────────────────────

    private void addAlerts(PdfBuilder pdf, List<AlertDto> alerts) {
        pdf.section("Alertas (" + alerts.size() + ")");
        if (alerts.isEmpty()) {
            pdf.note("Sin alertas: el inventario está en buen estado.");
            return;
        }
        List<Column> columns = List.of(
                Column.left("Nivel", 1.6f).withTone(level -> "Crítico".equals(level) ? Tone.CRITICAL : Tone.WARNING),
                Column.left("Alerta", 4f),
                Column.left("Detalle", 5f));
        pdf.table(columns, alerts.stream()
                .map(a -> new String[] { levelLabel(a.level()), a.title(), a.detail() })
                .toList());
    }

    /** Mismos nombres de severidad que muestra la app: Crítico y Aviso. */
    private String levelLabel(String level) {
        return "CRITICO".equals(level) ? "Crítico" : "Aviso";
    }

    private void addTopSellers(PdfBuilder pdf, List<DaySummaryData.TopSellerItem> topSellers) {
        pdf.section("Más vendidos del día");
        if (topSellers.isEmpty()) {
            pdf.note("Aún no hay ventas registradas hoy.");
            return;
        }
        List<Column> columns = List.of(
                Column.left("Producto", 7f),
                Column.right("Unidades", 2f));
        pdf.table(columns, topSellers.stream()
                .map(t -> new String[] { t.name(), String.valueOf(t.unitsSold()) })
                .toList());
    }
}
