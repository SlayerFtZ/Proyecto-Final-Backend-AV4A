package com.inventaria.api.sales.infrastructure;

import com.inventaria.api.sales.domain.SalePdfRenderer;
import com.inventaria.api.sales.presentation.SaleItemResponse;
import com.inventaria.api.sales.presentation.SaleResponse;
import com.inventaria.api.shared.pdf.PdfBuilder;
import com.inventaria.api.shared.pdf.PdfBuilder.Column;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SalePdfRendererImpl implements SalePdfRenderer {

    @Override
    public byte[] render(SaleResponse sale) {
        List<Column> columns = List.of(
                Column.left("Producto", 4f),
                Column.right("Cant.", 1f),
                Column.right("P. unitario", 2f),
                Column.right("Subtotal", 2f));

        List<String[]> rows = sale.items().stream()
                .map(i -> new String[] {
                        i.productName(),
                        String.valueOf(i.quantity()),
                        PdfBuilder.money(i.unitPrice()),
                        PdfBuilder.money(i.subtotal())
                })
                .toList();

        int units = sale.items().stream().mapToInt(SaleItemResponse::quantity).sum();

        // Misma disposición que el detalle de venta de la app: fecha, total y conteo de unidades arriba.
        return PdfBuilder.a5("Comprobante de venta #" + sale.id())
                .title("Comprobante de venta #" + sale.id())
                .heroCard(PdfBuilder.dateTime(sale.fecha()), PdfBuilder.money(sale.total()),
                        String.valueOf(units), PdfBuilder.plural(units, "unidad", "unidades"))
                .section("Productos")
                .table(columns, rows)
                .note("Gracias por su compra.")
                .build();
    }
}
