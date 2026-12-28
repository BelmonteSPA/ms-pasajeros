package com.belmonte.ms_pasajeros.service;

import com.belmonte.ms_pasajeros.dto.PasajeroContactoDTO;
import com.belmonte.ms_pasajeros.dto.PasajeroRequestDTO;
import com.belmonte.ms_pasajeros.dto.PasajeroResponseDTO;
import com.belmonte.ms_pasajeros.exception.EmailDuplicadoException;
import com.belmonte.ms_pasajeros.exception.PasajeroNoEncontradoException;
import com.belmonte.ms_pasajeros.model.Pasajero;
import com.belmonte.ms_pasajeros.repository.PasajeroRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PasajeroService {
    private final PasajeroRepository pasajeroRepository;

    @Autowired
    public PasajeroService(PasajeroRepository pasajeroRepository) {
        this.pasajeroRepository = pasajeroRepository;
    }

    //Mapeo Entidad -> ResponseDTO
    private PasajeroResponseDTO mapToDTO(Pasajero pasajero) {
        return new PasajeroResponseDTO(
                pasajero.getIdPasajero(),
                pasajero.getNombre(),
                pasajero.getEmail(),
                pasajero.getTelefono(),
                pasajero.getEmpresa(),
                pasajero.isActivo()
        );
    }

    //Mapeo RequestDTO -> Entidad
    private Pasajero mapToEntity(PasajeroRequestDTO dto) {
        return new Pasajero(
                null,
                dto.getNombre(),
                dto.getEmail(),
                dto.getTelefono(),
                dto.getEmpresa(),
                true,
                null
        );
    }

    private Pasajero buscarOFallar(Long id) {
        return pasajeroRepository
                .findById(id)
                .orElseThrow(() -> new PasajeroNoEncontradoException(id));
    }

    //***CRUD***
    //GET /pasajeros?pagina=0&tamano=100
    public List<PasajeroResponseDTO> mostrarPasajeros(int pagina, int tamano) {
        return pasajeroRepository
                .findAll(PageRequest.of(pagina, tamano, Sort.by("idPasajero")))
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    //GET /pasajeros/id
    public PasajeroResponseDTO mostrarPorId(Long id) {
        return mapToDTO(buscarOFallar(id));
    }

    //GET /pasajeros/id sin sesion  (lo llaman los otros microservicios)
    public PasajeroContactoDTO mostrarContacto(Long id) {
        Pasajero pasajero = buscarOFallar(id);
        return new PasajeroContactoDTO(
                pasajero.getIdPasajero(),
                pasajero.getNombre(),
                pasajero.getTelefono()
        );
    }

    //POST /pasajeros
    public PasajeroResponseDTO save(PasajeroRequestDTO dto) {
        if (pasajeroRepository.existsByEmail(dto.getEmail())) {
            throw new EmailDuplicadoException(dto.getEmail());
        }
        Pasajero guardado = pasajeroRepository.save(mapToEntity(dto));
        log.info(">>> Pasajero {} registrado correctamente", guardado.getIdPasajero());
        return mapToDTO(guardado);
    }

    //PUT /pasajeros/id
    public PasajeroResponseDTO editar(Long id, PasajeroRequestDTO dto) {
        Pasajero existente = buscarOFallar(id);

        //Si cambia el email, no puede pertenecer a otro pasajero
        if (!existente.getEmail().equalsIgnoreCase(dto.getEmail())
                && pasajeroRepository.existsByEmail(dto.getEmail())) {
            throw new EmailDuplicadoException(dto.getEmail());
        }

        existente.setNombre(dto.getNombre());
        existente.setEmail(dto.getEmail());
        existente.setTelefono(dto.getTelefono());
        existente.setEmpresa(dto.getEmpresa());
        // activo no se toca porque se maneja con PATCH /{id}/estado
        return mapToDTO(pasajeroRepository.save(existente));
    }

    //DELETE /pasajeros/id
    //borra los datos de la persona, pero conserva el id: sus viajes y reclamos lo siguen necesitando
    public void borrar(Long id) {
        Pasajero pasajero = buscarOFallar(id);
        pasajero.setNombre("Pasajero eliminado");
        pasajero.setEmail("eliminado-" + id + "@belmonte.invalid"); //.invalid nunca es un correo real
        pasajero.setTelefono(null);
        pasajero.setEmpresa(null);
        pasajero.setActivo(false);
        pasajeroRepository.save(pasajero);
        log.info(">>> Datos personales del pasajero {} eliminados", id);
    }

    //***EXTRAS***
    //PATCH /pasajeros/id/estado
    //recibe el valor final: suspender dos veces lo deja suspendido, no lo vuelve a habilitar
    public PasajeroResponseDTO cambiarEstado(Long id, boolean activo) {
        Pasajero pasajero = buscarOFallar(id);
        pasajero.setActivo(activo);
        PasajeroResponseDTO guardado = mapToDTO(pasajeroRepository.save(pasajero));
        log.info(">>> Pasajero {} queda {}", id, activo ? "activo" : "suspendido");
        return guardado;
    }

    //GET /pasajeros/id/validar  (lo consume ms-viajes via Feign)
    //devuelve true si el pasajero existe y esta activo
    public boolean validarPasajero(Long id) {
        return buscarOFallar(id).isActivo();
    }

    //GET /pasajeros/activos
    public List<PasajeroResponseDTO> mostrarActivos(int pagina, int tamano) {
        return pasajeroRepository
                .findByActivoTrue(PageRequest.of(pagina, tamano, Sort.by("idPasajero")))
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    //GET /pasajeros/empresa/{empresa}
    public List<PasajeroResponseDTO> mostrarPorEmpresa(String empresa, int pagina, int tamano) {
        return pasajeroRepository
                .findByEmpresaContainingIgnoreCase(
                        empresa,
                        PageRequest.of(pagina, tamano, Sort.by("nombre", "idPasajero"))
                )
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }
}
