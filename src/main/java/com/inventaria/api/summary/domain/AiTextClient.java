package com.inventaria.api.summary.domain;

public interface AiTextClient {

    /**
     * Llama al modelo de texto de IA configurado. Lanza AiUnavailableException ante cualquier fallo.
     */
    String generateText(String systemPrompt, String data);
}
