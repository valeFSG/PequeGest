package cl.duoc.pequegest.service;

import cl.duoc.pequegest.mongo.FichaForm;
import cl.duoc.pequegest.mongo.FichaNino;
import cl.duoc.pequegest.mongo.FichaNinoRepository;
import com.mongodb.client.result.UpdateResult;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * CRUD de fichas en MongoDB. Al crear o editar, valida el niño contra Oracle
 * (integración relacional + no relacional) y copia su nombre y nivel.
 */
@Service
public class FichaService {

    public static final List<String> TIPOS_OBSERVACION =
            List.of("ALIMENTACION", "SUENO", "SALUD", "CONDUCTA", "APRENDIZAJE");

    private final FichaNinoRepository repo;
    private final MongoTemplate mongo;
    private final JardinService jardin;

    public FichaService(FichaNinoRepository repo, MongoTemplate mongo, JardinService jardin) {
        this.repo = repo;
        this.mongo = mongo;
        this.jardin = jardin;
    }

    // ------------------------------------------------------------- READ
    public List<FichaNino> listar(String alergia) {
        return mongo(() -> (alergia == null || alergia.isBlank())
                ? repo.findAllByOrderByNivelAscNombreAsc()
                : repo.findBySaludAlergias(alergia.trim()));
    }

    public FichaNino obtener(long idNino) {
        return mongo(() -> repo.findByIdNino(idNino))
                .orElseThrow(() -> new NegocioException(404, "No existe ficha para el niño " + idNino));
    }

    // ------------------------------------------------------------- CREATE
    public FichaNino crear(FichaForm form) {
        if (form.getIdNino() == null) {
            throw new NegocioException(400, "Debe seleccionar un niño");
        }
        if (mongo(() -> repo.existsByIdNino(form.getIdNino()))) {
            throw new NegocioException(409, "El niño " + form.getIdNino() + " ya tiene ficha");
        }
        FichaNino ficha = new FichaNino();
        ficha.setIdNino(form.getIdNino());
        aplicarFormulario(ficha, form);
        return mongo(() -> repo.save(ficha));
    }

    // ------------------------------------------------------------- UPDATE
    public FichaNino actualizar(long idNino, FichaForm form) {
        FichaNino ficha = obtener(idNino);
        aplicarFormulario(ficha, form);
        return mongo(() -> repo.save(ficha));
    }

    /** Update parcial con el operador $push (sin reescribir todo el documento). */
    public void agregarObservacion(long idNino, String educadora, String tipo, String texto) {
        if (!TIPOS_OBSERVACION.contains(tipo) || texto == null || texto.isBlank()) {
            throw new NegocioException(400, "La observación necesita un tipo válido y un texto");
        }
        FichaNino.Observacion obs = new FichaNino.Observacion();
        obs.setFecha(LocalDate.now());
        obs.setEducadora(educadora == null || educadora.isBlank() ? "Sin registrar" : educadora.trim());
        obs.setTipo(tipo);
        obs.setTexto(texto.trim());

        UpdateResult r = mongo(() -> mongo.updateFirst(
                Query.query(Criteria.where("idNino").is(idNino)),
                new Update().push("observaciones", obs),
                FichaNino.class));
        if (r.getMatchedCount() == 0) {
            throw new NegocioException(404, "No existe ficha para el niño " + idNino);
        }
    }

    // ------------------------------------------------------------- DELETE
    public void eliminar(long idNino) {
        FichaNino ficha = obtener(idNino);
        mongo(() -> {
            repo.delete(ficha);
            return null;
        });
    }

    /** Niños de Oracle que todavía no tienen ficha (para el formulario de creación). */
    public List<Map<String, Object>> ninosSinFicha() {
        Set<Long> conFicha = mongo(() -> repo.findAll().stream()
                .map(FichaNino::getIdNino)
                .collect(java.util.stream.Collectors.toSet()));
        return jardin.ninos().stream()
                .filter(n -> !"RETIRADO".equals(n.get("ESTADO")))
                .filter(n -> !conFicha.contains(((Number) n.get("ID_NINO")).longValue()))
                .toList();
    }

    private void aplicarFormulario(FichaNino ficha, FichaForm form) {
        // Datos maestros desde Oracle: el niño debe existir en la base relacional
        Map<String, Object> nino = jardin.nino(ficha.getIdNino());
        ficha.setNombre((String) nino.get("NOMBRE"));
        ficha.setNivel((String) nino.get("NIVEL"));

        List<FichaNino.Contacto> contactos = form.contactosValidos();
        if (contactos.isEmpty()) {
            throw new NegocioException(400, "Debe ingresar al menos un contacto de emergencia (nombre y teléfono)");
        }
        ficha.setContactosEmergencia(contactos);
        ficha.getSalud().setAlergias(FichaForm.aLista(form.getAlergias()));
        ficha.getSalud().setCondiciones(FichaForm.aLista(form.getCondiciones()));
        ficha.getSalud().setGrupoSanguineo(form.getGrupoSanguineo());
        ficha.setAutorizadosRetiro(FichaForm.aLista(form.getAutorizadosRetiro()));
    }

    private <T> T mongo(java.util.function.Supplier<T> operacion) {
        try {
            return operacion.get();
        } catch (DataAccessException ex) {
            throw new NegocioException(500, "Error en MongoDB: " + ex.getMostSpecificCause().getMessage());
        }
    }
}
