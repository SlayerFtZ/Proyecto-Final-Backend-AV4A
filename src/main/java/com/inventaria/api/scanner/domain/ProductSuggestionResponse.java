package com.inventaria.api.scanner.domain;

public record ProductSuggestionResponse(
        String suggestedName,
        String suggestedCategory,
        Integer suggestedCategoryId,     // null si no hay coincidencia en la BD
        String productType,              // "Perecedero" | "Electronico" | "Ropa" | null
        String description
) {}
