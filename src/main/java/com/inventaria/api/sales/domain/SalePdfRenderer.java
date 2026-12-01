package com.inventaria.api.sales.domain;

import com.inventaria.api.sales.presentation.SaleResponse;

public interface SalePdfRenderer {

    /** Comprobante de una venta con sus productos y el total. */
    byte[] render(SaleResponse sale);
}
