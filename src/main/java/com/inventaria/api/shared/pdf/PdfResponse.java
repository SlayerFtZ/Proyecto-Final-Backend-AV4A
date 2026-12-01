package com.inventaria.api.shared.pdf;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * Arma la respuesta HTTP de una descarga de PDF.
 * El Content-Type se fija aquí y no con "produces" en el controller, para que un error
 * (404, 422...) se siga respondiendo como JSON con el formato ApiError.
 */
public final class PdfResponse {

    private PdfResponse() {}

    public static ResponseEntity<byte[]> of(PdfFile file) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.filename()).build().toString())
                .contentLength(file.content().length)
                .body(file.content());
    }
}
