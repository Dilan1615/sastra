package com.sastra.api.autorizaciones;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "autorizacion_rama")
public class AutorizacionRama {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autorizacion_id", nullable = false)
    private Autorizacion autorizacion;

    @Column(name = "proyecto_id", nullable = false)
    private Long proyectoId;

    @Column(nullable = false, length = 255)
    private String rama;

    @Column(nullable = false)
    private boolean activa = true;

    protected AutorizacionRama() {
    }

    public AutorizacionRama(Autorizacion autorizacion, Long proyectoId, String rama) {
        this.autorizacion = autorizacion;
        this.proyectoId = proyectoId;
        this.rama = rama;
        this.activa = true;
    }

    public Long getId() {
        return id;
    }

    public Autorizacion getAutorizacion() {
        return autorizacion;
    }

    public Long getProyectoId() {
        return proyectoId;
    }

    public String getRama() {
        return rama;
    }

    public boolean isActiva() {
        return activa;
    }

    public void desactivar() {
        this.activa = false;
    }
}
