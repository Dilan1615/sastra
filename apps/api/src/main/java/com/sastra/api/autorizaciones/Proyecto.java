package com.sastra.api.autorizaciones;

import com.sastra.api.auth.Desarrollador;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "proyecto")
public class Proyecto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String nombre;

    @Column(name = "url_repositorio", nullable = false, length = 500)
    private String urlRepositorio;

    @Column(nullable = false, length = 80)
    private String tecnologia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "propietario_id", nullable = false)
    private Desarrollador propietario;

    @ManyToMany
    @JoinTable(name = "proyecto_revisor",
            joinColumns = @JoinColumn(name = "proyecto_id"),
            inverseJoinColumns = @JoinColumn(name = "desarrollador_id"))
    private Set<Desarrollador> revisores = new HashSet<>();

    @Column(name = "creado_en", nullable = false)
    private Instant creadoEn = Instant.now();

    protected Proyecto() {
    }

    public Proyecto(String nombre, String urlRepositorio, String tecnologia, Desarrollador propietario) {
        this.nombre = nombre;
        this.urlRepositorio = urlRepositorio;
        this.tecnologia = tecnologia;
        this.propietario = propietario;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getUrlRepositorio() {
        return urlRepositorio;
    }

    public String getTecnologia() {
        return tecnologia;
    }

    public Desarrollador getPropietario() {
        return propietario;
    }

    public void actualizar(String nombre, String urlRepositorio, String tecnologia) {
        this.nombre = nombre;
        this.urlRepositorio = urlRepositorio;
        this.tecnologia = tecnologia;
    }

    public Set<Desarrollador> getRevisores() {
        return revisores;
    }

    public void agregarRevisor(Desarrollador revisor) {
        revisores.add(revisor);
    }

    public void quitarRevisor(Desarrollador revisor) {
        revisores.removeIf(actual -> actual.getId().equals(revisor.getId()));
    }

    public boolean esRevisor(Long desarrolladorId) {
        return revisores.stream().anyMatch(revisor -> revisor.getId().equals(desarrolladorId));
    }

    public boolean esPropietario(Long desarrolladorId) {
        return propietario != null && propietario.getId().equals(desarrolladorId);
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }
}
