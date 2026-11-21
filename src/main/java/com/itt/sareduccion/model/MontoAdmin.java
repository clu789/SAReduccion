package com.itt.sareduccion.model;

import java.math.BigDecimal;

/** Bloque: Class MontoAdmin - define la estructura y responsabilidades principales de esta clase/tipo. */
public final class MontoAdmin {

    private final Long idMonto;
    private final BigDecimal montoPago;
    private final String tipoMonto;

    // Bloque: Constructor MontoAdmin - inicializa dependencias/estado de la clase.
    public MontoAdmin(Long idMonto, BigDecimal montoPago, String tipoMonto) {
        this.idMonto = idMonto;
        this.montoPago = montoPago;
        this.tipoMonto = tipoMonto;
    }

    // Bloque: Método getIdMonto - implementa la lógica del proceso indicado.
    public Long getIdMonto() {
        return idMonto;
    }

    // Bloque: Método getMontoPago - implementa la lógica del proceso indicado.
    public BigDecimal getMontoPago() {
        return montoPago;
    }

    /** "INSCRIPCION" o "REINSCRIPCION". */
    public String getTipoMonto() {
        return tipoMonto;
    }
}


