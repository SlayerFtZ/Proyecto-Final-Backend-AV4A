package com.inventaria.api.reports.infrastructure;

import com.inventaria.api.reports.domain.LowStockBySupplierRow;
import com.inventaria.api.reports.domain.ReportPdfRenderer;
import com.inventaria.api.reports.domain.SaleDetailRow;
import com.inventaria.api.reports.domain.TotalByCategoryRow;
import com.inventaria.api.shared.pdf.PdfBuilder;
import com.inventaria.api.shared.pdf.PdfBuilder.Column;
import com.inventaria.api.shared.pdf.PdfBuilder.Tone;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class ReportPdfRendererImpl implements ReportPdfRenderer {

    @Override
    public byte[] renderLowStockBySupplier(List<LowStockBySupplierRow> rows) {
        PdfBuilder pdf = PdfBuilder.a4("Stock bajo por proveedor")
                .title("Stock bajo por proveedor")
                .subtitle("Generado: " + PdfBuilder.dateTime(LocalDateTime.now()));

        if (rows.isEmpty()) {
            return pdf.note("No hay productos con stock igual o menor al mínimo.").build();
        }

        // Las filas ya vienen ordenadas por proveedor; se conserva ese orden al agrupar.
        Map<Integer, List<LowStockBySupplierRow>> bySupplier = rows.stream()
                .collect(Collectors.groupingBy(LowStockBySupplierRow::getIdProveedor,
                        LinkedHashMap::new, Collectors.toList()));

        // Sin stock en rojo (crítico) y stock bajo en ámbar (aviso), igual que las alertas de la app.
        List<Column> columns = List.of(
                Column.left("Código", 2.4f),
                Column.left("Producto", 4.2f),
                Column.left("Tipo", 2f),
                Column.right("Stock", 1f).withTone(v -> "0".equals(v) ? Tone.CRITICAL : Tone.WARNING),
                Column.right("Mínimo", 1.2f),
                Column.right("Faltante", 1.3f));

        pdf.heroCard("Productos por reabastecer", String.valueOf(rows.size()),
                String.valueOf(bySupplier.size()), PdfBuilder.plural(bySupplier.size(), "proveedor", "proveedores"));

        for (List<LowStockBySupplierRow> group : bySupplier.values()) {
            LowStockBySupplierRow first = group.get(0);
            pdf.section(first.getProveedorNombre())
               .note("Teléfono: " + PdfBuilder.orDash(first.getTelefono())
                       + "   Correo: " + PdfBuilder.orDash(first.getCorreo()))
               .table(columns, group.stream().map(this::toLowStockCells).toList());
        }
        return pdf.build();
    }

    @Override
    public byte[] renderSaleDetails(List<SaleDetailRow> rows, LocalDate desde, LocalDate hasta) {
        PdfBuilder pdf = PdfBuilder.a4("Detalle de ventas")
                .title("Detalle de ventas")
                .subtitle("Periodo: " + (desde != null ? PdfBuilder.date(desde) : "inicio")
                        + " a " + (hasta != null ? PdfBuilder.date(hasta) : "hoy"))
                .subtitle("Generado: " + PdfBuilder.dateTime(LocalDateTime.now()));

        if (rows.isEmpty()) {
            return pdf.note("No hay ventas en el periodo seleccionado.").build();
        }

        List<Column> columns = List.of(
                Column.left("Venta", 1.3f),
                Column.left("Fecha", 2.4f),
                Column.left("Producto", 4.2f),
                Column.right("Cant.", 1f),
                Column.right("P. unitario", 2f),
                Column.right("Subtotal", 2f));

        Set<Integer> seenSales = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        long units = 0;
        List<String[]> cells = new ArrayList<>();

        for (SaleDetailRow row : rows) {
            // Cada fila es un renglón de venta; el número y la fecha solo se muestran en el primero.
            boolean firstOfSale = seenSales.add(row.getIdVenta());
            if (firstOfSale) {
                total = total.add(row.getTotal());
            }
            units += row.getCantidad();
            BigDecimal subtotal = row.getPrecioUnitario().multiply(BigDecimal.valueOf(row.getCantidad()));
            cells.add(new String[] {
                    firstOfSale ? "#" + row.getIdVenta() : "",
                    firstOfSale ? PdfBuilder.dateTime(row.getFecha()) : "",
                    row.getProductoNombre(),
                    String.valueOf(row.getCantidad()),
                    PdfBuilder.money(row.getPrecioUnitario()),
                    PdfBuilder.money(subtotal)
            });
        }

        return pdf.heroCard("Total vendido", PdfBuilder.money(total),
                        String.valueOf(seenSales.size()), PdfBuilder.plural(seenSales.size(), "venta", "ventas"))
                .note(units + " " + PdfBuilder.plural(units, "unidad vendida", "unidades vendidas"))
                .table(columns, cells)
                .build();
    }

    @Override
    public byte[] renderTotalByCategory(List<TotalByCategoryRow> rows) {
        PdfBuilder pdf = PdfBuilder.a4("Total vendido por categoría")
                .title("Total vendido por categoría")
                .subtitle("Generado: " + PdfBuilder.dateTime(LocalDateTime.now()));

        if (rows.isEmpty()) {
            return pdf.note("No hay categorías registradas.").build();
        }

        List<Column> columns = List.of(
                Column.left("Categoría", 5f),
                Column.right("Unidades vendidas", 2.5f),
                Column.right("Total vendido", 2.5f));

        long units = 0;
        BigDecimal total = BigDecimal.ZERO;
        List<String[]> cells = new ArrayList<>();

        for (TotalByCategoryRow row : rows) {
            units += row.getUnidadesVendidas();
            total = total.add(row.getTotalVendido());
            cells.add(new String[] {
                    row.getCategoria(),
                    String.valueOf(row.getUnidadesVendidas()),
                    PdfBuilder.money(row.getTotalVendido())
            });
        }

        return pdf.heroCard("Total vendido", PdfBuilder.money(total),
                        String.valueOf(units), PdfBuilder.plural(units, "unidad", "unidades"))
                .table(columns, cells)
                .build();
    }

    // ── métodos auxiliares privados ─────────────────────────────────────────────

    private String[] toLowStockCells(LowStockBySupplierRow row) {
        // Faltante: unidades que faltan para llegar al stock mínimo (0 si ya está en el mínimo).
        int missing = Math.max(0, row.getStockMinimo() - row.getStock());
        return new String[] {
                PdfBuilder.orDash(row.getCodigoBarras()),
                row.getProductoNombre(),
                row.getTipo(),
                String.valueOf(row.getStock()),
                String.valueOf(row.getStockMinimo()),
                String.valueOf(missing)
        };
    }
}
