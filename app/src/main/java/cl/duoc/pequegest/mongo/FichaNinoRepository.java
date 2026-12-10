package cl.duoc.pequegest.mongo;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface FichaNinoRepository extends MongoRepository<FichaNino, String> {

    Optional<FichaNino> findByIdNino(Long idNino);

    boolean existsByIdNino(Long idNino);

    /** Busca dentro del arreglo salud.alergias -> { "salud.alergias": ?0 } */
    List<FichaNino> findBySaludAlergias(String alergia);

    List<FichaNino> findAllByOrderByNivelAscNombreAsc();
}
