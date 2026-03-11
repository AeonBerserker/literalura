package com.aeon.literalura.literatura.repository;

import com.aeon.literalura.literatura.model.Autor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AutorRepository extends JpaRepository<Autor, Long> {

    // autores vivos en un año determinado:
    // nacimiento <= año y (muerte es null o muerte >= año)
    List<Autor> findByAnioNacimientoLessThanEqualAndAnioMuerteGreaterThanEqual(
            Integer anioNacimiento, Integer anioMuerte
    );

    Optional<Autor> findByNombreIgnoreCase(String nombre);
}
