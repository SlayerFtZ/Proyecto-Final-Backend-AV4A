package com.inventaria.api.scanner.domain;

import java.util.List;

public interface AiVisionClient {

    /**
     * Envía una imagen al modelo de visión y devuelve una sugerencia de producto.
     * Lanza AiUnavailableException ante cualquier fallo.
     */
    ProductSuggestionResponse analyze(byte[] image, String contentType, List<String> categories);
}
