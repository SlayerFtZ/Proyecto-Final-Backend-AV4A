package com.inventaria.api.shared.error;

import org.springframework.http.HttpStatus;

public class ExportLimitExceededException extends DomainException {

    public ExportLimitExceededException(int maxRows) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "EXPORTACION_EXCEDIDA",
                "El reporte supera el máximo de " + maxRows + " filas exportables. Reduce el rango o los filtros");
    }
}
