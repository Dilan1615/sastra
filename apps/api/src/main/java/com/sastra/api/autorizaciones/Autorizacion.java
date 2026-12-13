package com.sastra.api.autorizaciones;

import com.sastra.api.auth.Desarrollador;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "autorizacion")
public class Autorizacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proyecto_id", nullable = false)
    private Proyecto proyecto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "desarrollador_id", nullable = false)
    private Desarrollador desarrollador;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "fecha_vencimiento", nullable = false)
    private LocalDate fechaVencimiento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoAutorizacion estado = EstadoAutorizacion.ACTIVA;

    @Column(name = "documento_pdf", nullable = false, columnDefinition = "bytea")
    private byte[] documentoPdf;

    @Column(name = "hash_sha256", nullable = false, length = 64)
    private String hashSha256;

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn = Instant.now();

    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn = Instant.now();

    protected Autorizacion() {
    }

    public Autorizacion(Proyecto proyecto, Desarrollador desarrollador, LocalDate fecha,
                        LocalDate fechaVencimiento, byte[] documentoPdf, String hashSha256) {
        this.proyecto = proyecto;
        this.desarrollador = desarrollador;
        this.fecha = fecha;
        this.fechaVencimiento = fechaVencimiento;
        this.documentoPdf = documentoPdf;
        this.hashSha256 = hashSha256;
        this.estado = EstadoAutorizacion.ACTIVA;
    }

    public Long getId() {
        return id;
    }

    public Proyecto getProyecto() {
        return proyecto;
    }

    public Desarrollador getDesarrollador() {
        return desarrollador;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public EstadoAutorizacion getEstado() {
        return estado;
    }

    public byte[] getDocumentoPdf() {
        return documentoPdf;
    }

    public String getHashSha256() {
        return hashSha256;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }

    public Instant getActualizadoEn() {
        return actualizadoEn;
    }

    public boolean estaVencida(LocalDate hoy) {
        return estado == EstadoAutorizacion.ACTIVA && fechaVencimiento.isBefore(hoy);
    }

    private void cambiarEstado(EstadoAutorizacion nuevo) {
        this.estado = nuevo;
        this.actualizadoEn = Instant.now();
    }

    public void revocar() {
        cambiarEstado(EstadoAutorizacion.REVOCADA);
    }

    public void renovar() {
        cambiarEstado(EstadoAutorizacion.RENOVADA);
    }

    public void vencer() {
        cambiarEstado(EstadoAutorizacion.VENCIDA);
    }
}
