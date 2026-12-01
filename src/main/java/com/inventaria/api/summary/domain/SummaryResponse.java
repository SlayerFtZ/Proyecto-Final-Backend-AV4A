package com.inventaria.api.summary.domain;

import java.time.LocalDateTime;
import java.util.List;

public record SummaryResponse(
        LocalDateTime generatedAt,
        String origin,      // "IA" | "LOCAL" | null — se omite en el JSON de /datos
        String text,        // null en /datos — se omite por la configuración non_null de Jackson
        List<AlertDto> alerts,
        DaySummaryData data
) {}
