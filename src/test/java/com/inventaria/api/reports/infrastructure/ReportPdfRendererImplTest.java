package com.inventaria.api.reports.infrastructure;

import com.inventaria.api.reports.domain.LowStockBySupplierRow;
import com.inventaria.api.reports.domain.SaleDetailRow;
import com.inventaria.api.reports.domain.TotalByCategoryRow;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static com.inventaria.api.shared.pdf.PdfTestSupport.isPdf;
import static com.inventaria.api.shared.pdf.PdfTestSupport.textOf;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportPdfRendererImplTest {

    private final ReportPdfRendererImpl renderer = new ReportPdfRendererImpl();

    // ── Stock bajo por proveedor ─────────────────────────────────────────────

    @Test
    void lowStock_groupsProductsBySupplier() throws Exception {
        byte[] pdf = renderer.renderLowStockBySupplier(List.of(
                lowStock(1, "Distribuidora Norte", "Leche entera", 2, 10),
                lowStock(1, "Distribuidora Norte", "Yogurt", 0, 5),
                lowStock(2, "ElectroImport", "Cable USB-C", 3, 5)));

        assertTrue(isPdf(pdf));
        String text = textOf(pdf);
        assertTrue(text.contains("Stock bajo por proveedor"));
        assertTrue(text.contains("Productos por reabastecer"));
        assertTrue(text.contains("Distribuidora Norte"));
        assertTrue(text.contains("ElectroImport"));
        assertTrue(text.contains("Leche entera"));
        assertTrue(text.contains("Cable USB-C"));
        assertEquals(1, occurrences(text, "Distribuidora Norte"), "El proveedor se muestra una sola vez");
    }

    @Test
    void lowStock_empty_showsMessage() throws Exception {
        byte[] pdf = renderer.renderLowStockBySupplier(List.of());

        assertTrue(isPdf(pdf));
        assertTrue(textOf(pdf).contains("No hay productos con stock"));
    }

    // ── Detalle de ventas ────────────────────────────────────────────────────

    @Test
    void saleDetails_showsItemsAndTotals() throws Exception {
        LocalDateTime fecha = LocalDateTime.of(2026, 3, 15, 10, 30);
        byte[] pdf = renderer.renderSaleDetails(List.of(
                saleRow(7, fecha, "130.00", "Audífonos", 1, "100.00"),
                saleRow(7, fecha, "130.00", "Cable USB-C", 1, "30.00"),
                saleRow(6, fecha.minusDays(1), "75.00", "Leche entera", 3, "25.00")),
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31));

        assertTrue(isPdf(pdf));
        String text = textOf(pdf);
        assertTrue(text.contains("Detalle de ventas"));
        assertTrue(text.contains("01/03/2026"), "Muestra el inicio del periodo");
        assertTrue(text.contains("31/03/2026"), "Muestra el fin del periodo");
        assertTrue(text.contains("Audífonos"), "Conserva las tildes");
        assertTrue(text.contains("Leche entera"));
        // El total de cada venta se cuenta una sola vez: 130 + 75 = 205.
        assertTrue(text.contains("Total vendido"));
        assertTrue(text.contains("$205.00"));
        assertTrue(text.contains("2" + "\n ventas"), "Cuenta 2 ventas distintas");
        assertTrue(text.contains("5 unidades vendidas"));
    }

    @Test
    void saleDetails_withoutDates_showsOpenPeriod() throws Exception {
        byte[] pdf = renderer.renderSaleDetails(List.of(), null, null);

        String text = textOf(pdf);
        assertTrue(text.contains("inicio a hoy"));
        assertTrue(text.contains("No hay ventas"));
    }

    // ── Total por categoría ──────────────────────────────────────────────────

    @Test
    void totalByCategory_showsRowsAndGrandTotal() throws Exception {
        byte[] pdf = renderer.renderTotalByCategory(List.of(
                category("Lácteos", 10, "250.50"),
                category("Bebidas", 4, "100.00")));

        assertTrue(isPdf(pdf));
        String text = textOf(pdf);
        assertTrue(text.contains("Lácteos"));
        assertTrue(text.contains("Bebidas"));
        assertTrue(text.contains("$350.50"), "Muestra el total general en la tarjeta");
        assertTrue(text.contains("14\n unidades"));
    }

    @Test
    void totalByCategory_empty_showsMessage() throws Exception {
        byte[] pdf = renderer.renderTotalByCategory(List.of());

        assertTrue(textOf(pdf).contains("No hay categorías"));
    }

    // ── métodos auxiliares ────────────────────────────────────────────────────

    private LowStockBySupplierRow lowStock(int supplierId, String supplier, String product, int stock, int minimum) {
        LowStockBySupplierRow row = mock(LowStockBySupplierRow.class);
        when(row.getIdProveedor()).thenReturn(supplierId);
        when(row.getProveedorNombre()).thenReturn(supplier);
        when(row.getTelefono()).thenReturn("555-1234");
        when(row.getCorreo()).thenReturn(null);
        when(row.getCodigoBarras()).thenReturn("7501234567890");
        when(row.getProductoNombre()).thenReturn(product);
        when(row.getStock()).thenReturn(stock);
        when(row.getStockMinimo()).thenReturn(minimum);
        when(row.getTipo()).thenReturn("Perecedero");
        return row;
    }

    private SaleDetailRow saleRow(int saleId, LocalDateTime fecha, String total,
                                  String product, int quantity, String unitPrice) {
        SaleDetailRow row = mock(SaleDetailRow.class);
        when(row.getIdVenta()).thenReturn(saleId);
        when(row.getFecha()).thenReturn(fecha);
        when(row.getTotal()).thenReturn(new BigDecimal(total));
        when(row.getProductoNombre()).thenReturn(product);
        when(row.getCantidad()).thenReturn(quantity);
        when(row.getPrecioUnitario()).thenReturn(new BigDecimal(unitPrice));
        return row;
    }

    private TotalByCategoryRow category(String name, long units, String total) {
        TotalByCategoryRow row = mock(TotalByCategoryRow.class);
        when(row.getCategoria()).thenReturn(name);
        when(row.getUnidadesVendidas()).thenReturn(units);
        when(row.getTotalVendido()).thenReturn(new BigDecimal(total));
        return row;
    }

    private int occurrences(String text, String fragment) {
        int count = 0;
        for (int i = text.indexOf(fragment); i >= 0; i = text.indexOf(fragment, i + fragment.length())) {
            count++;
        }
        return count;
    }
}
