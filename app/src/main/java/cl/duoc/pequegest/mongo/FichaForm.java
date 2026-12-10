package cl.duoc.pequegest.mongo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Datos del formulario web / JSON de la API para crear o editar una ficha.
 * Las listas simples se escriben separadas por coma.
 */
public class FichaForm {

    private Long idNino;
    private String alergias = "";
    private String condiciones = "";
    private String grupoSanguineo = "";
    private String autorizadosRetiro = "";
    private List<FichaNino.Contacto> contactos = new ArrayList<>();

    public FichaForm() {
        completarContactos();
    }

    public static FichaForm desde(FichaNino f) {
        FichaForm form = new FichaForm();
        form.idNino = f.getIdNino();
        form.alergias = String.join(", ", f.getSalud().getAlergias());
        form.condiciones = String.join(", ", f.getSalud().getCondiciones());
        form.grupoSanguineo = f.getSalud().getGrupoSanguineo();
        form.autorizadosRetiro = String.join(", ", f.getAutorizadosRetiro());
        form.contactos = new ArrayList<>(f.getContactosEmergencia());
        form.completarContactos();
        return form;
    }

    /** Deja siempre 3 filas de contacto en el formulario. */
    public final void completarContactos() {
        while (contactos.size() < 3) {
            contactos.add(new FichaNino.Contacto());
        }
    }

    public static List<String> aLista(String texto) {
        if (texto == null || texto.isBlank()) {
            return new ArrayList<>();
        }
        return Arrays.stream(texto.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public List<FichaNino.Contacto> contactosValidos() {
        return contactos.stream()
                .filter(c -> c.getNombre() != null && !c.getNombre().isBlank()
                        && c.getTelefono() != null && !c.getTelefono().isBlank())
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public Long getIdNino() { return idNino; }
    public void setIdNino(Long idNino) { this.idNino = idNino; }
    public String getAlergias() { return alergias; }
    public void setAlergias(String alergias) { this.alergias = alergias; }
    public String getCondiciones() { return condiciones; }
    public void setCondiciones(String condiciones) { this.condiciones = condiciones; }
    public String getGrupoSanguineo() { return grupoSanguineo; }
    public void setGrupoSanguineo(String grupoSanguineo) { this.grupoSanguineo = grupoSanguineo; }
    public String getAutorizadosRetiro() { return autorizadosRetiro; }
    public void setAutorizadosRetiro(String autorizadosRetiro) { this.autorizadosRetiro = autorizadosRetiro; }
    public List<FichaNino.Contacto> getContactos() { return contactos; }
    public void setContactos(List<FichaNino.Contacto> contactos) { this.contactos = contactos; }
}
