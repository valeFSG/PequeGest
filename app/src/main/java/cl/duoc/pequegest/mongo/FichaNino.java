package cl.duoc.pequegest.mongo;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Documento de la colección fichas_ninos (MongoDB Atlas).
 * Guarda información semiestructurada del niño embebida en un solo documento.
 * idNino enlaza con NINO.ID_NINO de Oracle.
 */
@Document("fichas_ninos")
public class FichaNino {

    @Id
    private String id;
    private Long idNino;
    private String nombre;
    private String nivel;
    private Salud salud = new Salud();
    private List<Contacto> contactosEmergencia = new ArrayList<>();
    private List<String> autorizadosRetiro = new ArrayList<>();
    private List<Observacion> observaciones = new ArrayList<>();

    public static class Salud {
        private List<String> alergias = new ArrayList<>();
        private List<String> condiciones = new ArrayList<>();
        private String grupoSanguineo;

        public List<String> getAlergias() { return alergias; }
        public void setAlergias(List<String> alergias) { this.alergias = alergias; }
        public List<String> getCondiciones() { return condiciones; }
        public void setCondiciones(List<String> condiciones) { this.condiciones = condiciones; }
        public String getGrupoSanguineo() { return grupoSanguineo; }
        public void setGrupoSanguineo(String grupoSanguineo) { this.grupoSanguineo = grupoSanguineo; }
    }

    public static class Contacto {
        private String nombre;
        private String parentesco;
        private String telefono;

        public Contacto() {
        }

        public Contacto(String nombre, String parentesco, String telefono) {
            this.nombre = nombre;
            this.parentesco = parentesco;
            this.telefono = telefono;
        }

        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getParentesco() { return parentesco; }
        public void setParentesco(String parentesco) { this.parentesco = parentesco; }
        public String getTelefono() { return telefono; }
        public void setTelefono(String telefono) { this.telefono = telefono; }
    }

    public static class Observacion {
        private LocalDate fecha;
        private String educadora;
        private String tipo;
        private String texto;

        public LocalDate getFecha() { return fecha; }
        public void setFecha(LocalDate fecha) { this.fecha = fecha; }
        public String getEducadora() { return educadora; }
        public void setEducadora(String educadora) { this.educadora = educadora; }
        public String getTipo() { return tipo; }
        public void setTipo(String tipo) { this.tipo = tipo; }
        public String getTexto() { return texto; }
        public void setTexto(String texto) { this.texto = texto; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Long getIdNino() { return idNino; }
    public void setIdNino(Long idNino) { this.idNino = idNino; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getNivel() { return nivel; }
    public void setNivel(String nivel) { this.nivel = nivel; }
    public Salud getSalud() { return salud; }
    public void setSalud(Salud salud) { this.salud = salud; }
    public List<Contacto> getContactosEmergencia() { return contactosEmergencia; }
    public void setContactosEmergencia(List<Contacto> contactosEmergencia) { this.contactosEmergencia = contactosEmergencia; }
    public List<String> getAutorizadosRetiro() { return autorizadosRetiro; }
    public void setAutorizadosRetiro(List<String> autorizadosRetiro) { this.autorizadosRetiro = autorizadosRetiro; }
    public List<Observacion> getObservaciones() { return observaciones; }
    public void setObservaciones(List<Observacion> observaciones) { this.observaciones = observaciones; }
}
