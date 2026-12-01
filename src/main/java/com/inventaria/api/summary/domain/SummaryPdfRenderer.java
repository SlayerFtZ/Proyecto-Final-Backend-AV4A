package com.inventaria.api.summary.domain;

public interface SummaryPdfRenderer {

    /** Resumen del día con ventas, texto, alertas y más vendidos. */
    byte[] render(SummaryResponse summary);
}
