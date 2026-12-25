package proyectasaber.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

@Entity
@Table(name = "liquidacion")
public class LiquidacionEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_liquidacion")
    private int idLiquidacion;

    @Column(name = "id_usuario_creador", nullable = false)
    public int idUsuario;

    @Column(name = "periodo_inicio_liquidacion", nullable = false)
    public LocalDate periodoInicio;

    @Column(name = "periodo_fin_liquidacion", nullable = false)
    public LocalDate periodoFin;

    @Column(name = "fecha_corte_liquidacion", nullable = false)
    public LocalDate fechaCorte;

    @Column(name = "monto_bruto_liquidacion", nullable = false, precision = 12, scale = 2)
    public BigDecimal bruto = BigDecimal.ZERO;

    @Column(name = "monto_comisiones_liquidacion", nullable = false, precision = 12, scale = 2)
    public BigDecimal comisiones = BigDecimal.ZERO;

    @Column(name = "retenciones_liquidacion", nullable = false, precision = 12, scale = 2)
    public BigDecimal retenciones = BigDecimal.ZERO;

    @Column(name = "ajustes_liquidacion", nullable = false, precision = 12, scale = 2)
    public BigDecimal ajustes = BigDecimal.ZERO;

    @Column(name = "monto_neto_liquidacion", nullable = false, precision = 12, scale = 2)
    public BigDecimal neto = BigDecimal.ZERO;

    @Column(name = "estado_liquidacion", nullable = false, length = 15)
    public String estado = "PREPARADA";

    @Column(name = "id_preparado_por")
    public Integer idPreparadoPor;

    @Column(name = "id_aprobado_por")
    public Integer idAprobadoPor;

    @Column(name = "id_pagado_por")
    public Integer idPagadoPor;

    @Column(name = "id_metodo_pago_creador")
    public Integer idMetodo;

    @Column(name = "metodo_pago_resumen", length = 255)
    public String metodoResumen;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_creacion_liquidacion", insertable = false, updatable = false)
    public Date fechaCreacion;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_aprobacion_liquidacion")
    public Date fechaAprobacion;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "fecha_pago_liquidacion")
    public Date fechaPago;

    @Column(name = "referencia_pago_liquidacion", length = 120)
    public String referenciaPago;

    @Column(name = "comprobante_url_liquidacion", length = 500)
    public String comprobante;

    @Column(name = "observacion_liquidacion", length = 500)
    public String observacion;

    public int getIdLiquidacion() { return idLiquidacion; }
    public void setIdLiquidacion(int idLiquidacion) { this.idLiquidacion = idLiquidacion; }
}
