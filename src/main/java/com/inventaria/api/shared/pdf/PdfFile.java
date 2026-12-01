package com.inventaria.api.shared.pdf;

/** PDF ya generado, con el nombre sugerido para la descarga. */
public record PdfFile(String filename, byte[] content) {}
