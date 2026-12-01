package com.inventaria.api.sales.infrastructure;

import com.inventaria.api.sales.presentation.SaleItemResponse;
import com.inventaria.api.sales.presentation.SaleResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static com.inventaria.api.shared.pdf.PdfTestSupport.isPdf;
import static com.inventaria.api.shared.pdf.PdfTestSupport.textOf;
import static org.junit.jupiter.api.Assertions.*;

class SalePdfRendererImplTest {

    private final SalePdfRendererImpl renderer = new SalePdfRendererImpl();

    @Test
    void render_showsNumberItemsAndTotal() throws Exception {
        SaleResponse sale = new SaleResponse(42, LocalDateTime.of(2026, 3, 15, 10, 30),
                new BigDecimal("130.00"),
                List.of(new SaleItemResponse(1, 10, "Audífonos", 1, new BigDecimal("100.00"), new BigDecimal("100.00")),
                        new SaleItemResponse(2, 11, "Cable USB-C", 1, new BigDecimal("30.00"), new BigDecimal("30.00"))));

        byte[] pdf = renderer.render(sale);

        assertTrue(isPdf(pdf));
        String text = textOf(pdf);
        assertTrue(text.contains("Comprobante de venta #42"));
        assertTrue(text.contains("15/03/2026 10:30"));
        assertTrue(text.contains("Audífonos"));
        assertTrue(text.contains("Cable USB-C"));
        assertTrue(text.contains("$130.00"));
        assertTrue(text.contains("2\n unidades"));
        assertTrue(text.contains("Productos"));
    }
}
