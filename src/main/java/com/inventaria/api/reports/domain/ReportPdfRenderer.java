package com.inventaria.api.reports.domain;

import java.time.LocalDate;
import java.util.List;

public interface ReportPdfRenderer {

    /** Productos con stock bajo agrupados por proveedor, pensado como lista de pedido. */
    byte[] renderLowStockBySupplier(List<LowStockBySupplierRow> rows);

    /** Ventas con su detalle; desde/hasta null significan "sin límite" y solo se usan para el encabezado. */
    byte[] renderSaleDetails(List<SaleDetailRow> rows, LocalDate desde, LocalDate hasta);

    byte[] renderTotalByCategory(List<TotalByCategoryRow> rows);
}
