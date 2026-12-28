package com.belmonte.ms_pasajeros.repository;

import com.belmonte.ms_pasajeros.model.Pasajero;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PasajeroRepository extends JpaRepository<Pasajero, Long> {

    //Verificar si un email ya esta registrado
    boolean existsByEmail(String email);

    //***EXTRAS***
    //Buscar pasajeros activos
    List<Pasajero> findByActivoTrue(Pageable pagina);

    //Buscar por una parte del nombre de la empresa. Spring trata % y _ como texto, no como comodines
    List<Pasajero> findByEmpresaContainingIgnoreCase(String empresa, Pageable pagina);
}
