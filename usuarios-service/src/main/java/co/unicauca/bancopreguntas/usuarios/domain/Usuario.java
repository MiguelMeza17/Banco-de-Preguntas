package co.unicauca.bancopreguntas.usuarios.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Perfil del usuario dentro del banco de preguntas. Desde el corte 3 las credenciales viven en
 * Keycloak (que guarda la contrasena con un hash seguro, RNF-08): aqui solo quedan los datos del
 * perfil, el rol y el enlace con la cuenta externa ({@code idExterno}). El {@code id} de este
 * perfil viaja en el token como claim {@code usuario_id} y es el que usan los demas servicios.
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String login;

    @Column(name = "nombre_completo", nullable = false, length = 120)
    private String nombreCompleto;

    @Column(length = 120)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Rol rol;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoUsuario estado;

    /** Identificador de la cuenta en Keycloak; nulo hasta que se crea alla. */
    @Column(name = "id_externo", length = 64)
    private String idExterno;

    @Column(name = "fecha_registro", nullable = false)
    private Instant fechaRegistro;

    protected Usuario() {
        // requerido por JPA
    }

    public Usuario(String login, String nombreCompleto, String email, Rol rol) {
        this.login = login;
        this.nombreCompleto = nombreCompleto;
        this.email = email;
        this.rol = rol;
        this.estado = EstadoUsuario.ACTIVO;
        this.fechaRegistro = Instant.now();
    }

    public boolean estaActivo() {
        return estado == EstadoUsuario.ACTIVO;
    }

    public void cambiarEstado(EstadoUsuario nuevoEstado) {
        if (nuevoEstado == null) {
            throw new IllegalArgumentException("Debe indicar el estado.");
        }
        this.estado = nuevoEstado;
    }

    /** Enlaza el perfil con su cuenta en el proveedor de identidad. */
    public void enlazarCuenta(String idExterno) {
        if (idExterno == null || idExterno.isBlank()) {
            throw new IllegalArgumentException("El identificador externo no puede estar vacio.");
        }
        this.idExterno = idExterno;
    }

    public boolean tieneCuentaEnlazada() {
        return idExterno != null;
    }

    /** Nombre de pila para el proveedor de identidad (la primera palabra del nombre completo). */
    public String nombres() {
        String limpio = nombreCompleto.strip();
        int espacio = limpio.indexOf(' ');
        return espacio < 0 ? limpio : limpio.substring(0, espacio);
    }

    /** Apellidos para el proveedor de identidad; si no hay, se repite el nombre. */
    public String apellidos() {
        String limpio = nombreCompleto.strip();
        int espacio = limpio.indexOf(' ');
        return espacio < 0 ? limpio : limpio.substring(espacio + 1).strip();
    }

    public Long getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getEmail() {
        return email;
    }

    public Rol getRol() {
        return rol;
    }

    public EstadoUsuario getEstado() {
        return estado;
    }

    public String getIdExterno() {
        return idExterno;
    }

    public Instant getFechaRegistro() {
        return fechaRegistro;
    }
}
