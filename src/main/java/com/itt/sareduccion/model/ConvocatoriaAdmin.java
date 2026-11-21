package com.itt.sareduccion.model;

import java.time.LocalDate;

/** Bloque: Class ConvocatoriaAdmin - define la estructura y responsabilidades principales de esta clase/tipo. */
public final class ConvocatoriaAdmin {

    private final Long idConvocatoria;
    private final LocalDate fechaInicio;
    private final LocalDate fechaFin;
    private final LocalDate fechaLimiteAutorizacion;
    private final LocalDate fechaLimiteAplicacion;
    private final Integer periodo;
    private final Integer anio;
    private final boolean activa;

    public ConvocatoriaAdmin(Long idConvocatoria, LocalDate fechaInicio, LocalDate fechaFin,
            LocalDate fechaLimiteAutorizacion, LocalDate fechaLimiteAplicacion,
            Integer periodo, Integer anio, boolean activa) {
        this.idConvocatoria = idConvocatoria;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.fechaLimiteAutorizacion = fechaLimiteAutorizacion;
        this.fechaLimiteAplicacion = fechaLimiteAplicacion;
        this.periodo = periodo;
        this.anio = anio;
        this.activa = activa;
    }

    // Bloque: Método getIdConvocatoria - implementa la lógica del proceso indicado.
    public Long getIdConvocatoria() {
        return idConvocatoria;
    }

    // Bloque: Método getFechaInicio - implementa la lógica del proceso indicado.
    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    // Bloque: Método getFechaFin - implementa la lógica del proceso indicado.
    public LocalDate getFechaFin() {
        return fechaFin;
    }

    // Bloque: Método getFechaLimiteAutorizacion - implementa la lógica del proceso indicado.
    public LocalDate getFechaLimiteAutorizacion() {
        return fechaLimiteAutorizacion;
    }

    // Bloque: Método getFechaLimiteAplicacion - implementa la lógica del proceso indicado.
    public LocalDate getFechaLimiteAplicacion() {
        return fechaLimiteAplicacion;
    }

    // Bloque: Método getPeriodo - implementa la lógica del proceso indicado.
    public Integer getPeriodo() {
        return periodo;
    }

    // Bloque: Método getAnio - implementa la lógica del proceso indicado.
    public Integer getAnio() {
        return anio;
    }

    // Bloque: Método isActiva - implementa la lógica del proceso indicado.
    public boolean isActiva() {
        return activa;
    }
}


