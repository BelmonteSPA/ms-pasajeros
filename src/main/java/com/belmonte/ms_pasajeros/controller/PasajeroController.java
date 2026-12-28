package com.belmonte.ms_pasajeros.controller;

import com.belmonte.ms_pasajeros.dto.EstadoDTO;
import com.belmonte.ms_pasajeros.dto.PasajeroContactoDTO;
import com.belmonte.ms_pasajeros.dto.PasajeroRequestDTO;
import com.belmonte.ms_pasajeros.dto.PasajeroResponseDTO;
import com.belmonte.ms_pasajeros.security.UsuarioSesion;
import com.belmonte.ms_pasajeros.service.PasajeroService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

//Cada metodo comprueba quien llama. Sin sesion solo se responde lo que piden los otros microservicios,
//que llaman directo: el api-gateway siempre envia la cabecera X-User-Rol
@RestController
@RequestMapping("/api/v1/pasajeros")
public class PasajeroController {
    private final PasajeroService pasajeroService;

    @Autowired
    public PasajeroController(PasajeroService pasajeroService) {
        this.pasajeroService = pasajeroService;
    }

    //***CRUD***
    //GET /pasajeros?pagina=0&tamano=100
    @GetMapping
    public ResponseEntity<List<PasajeroResponseDTO>> getTodos(
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "100") @Min(1) @Max(200) int tamano,
            UsuarioSesion usuario
    ) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(pasajeroService.mostrarPasajeros(pagina, tamano));
    }

    //GET /pasajeros/id  (ficha completa: solo ese pasajero o el administrador; 404 si no existe)
    @GetMapping("{id}")
    public ResponseEntity<PasajeroResponseDTO> getPorId(@PathVariable Long id, UsuarioSesion usuario) {
        usuario.exigirPasajero(id);
        return ResponseEntity.ok(pasajeroService.mostrarPorId(id));
    }

    //GET /pasajeros/id  sin sesion: lo llaman ms-viajes y ms-auth, y reciben solo los datos de contacto
    @GetMapping(value = "{id}", headers = "!X-User-Rol")
    public ResponseEntity<PasajeroContactoDTO> getContacto(@PathVariable Long id) {
        return ResponseEntity.ok(pasajeroService.mostrarContacto(id));
    }

    //POST /pasajeros  (400 si hay errores de validacion, 409 si el email ya existe)
    @PostMapping
    public ResponseEntity<PasajeroResponseDTO> postPasajero(
            @Valid @RequestBody PasajeroRequestDTO dto,
            UsuarioSesion usuario
    ) {
        usuario.exigirAdmin();
        return crear(dto);
    }

    //POST /pasajeros  sin sesion: lo llama ms-auth cuando alguien se registra en la app
    @PostMapping(headers = "!X-User-Rol")
    public ResponseEntity<PasajeroResponseDTO> postRegistro(@Valid @RequestBody PasajeroRequestDTO dto) {
        return crear(dto);
    }

    private ResponseEntity<PasajeroResponseDTO> crear(PasajeroRequestDTO dto) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(pasajeroService.save(dto));
    }

    //PUT /pasajeros/id  (preserva el estado activo)
    @PutMapping("{id}")
    public ResponseEntity<PasajeroResponseDTO> putPasajero(
            @PathVariable Long id,
            @Valid @RequestBody PasajeroRequestDTO dto,
            UsuarioSesion usuario
    ) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(pasajeroService.editar(id, dto));
    }

    //DELETE /pasajeros/id  (borra sus datos personales; el id se conserva para el historial)
    @DeleteMapping("{id}")
    public ResponseEntity<Void> deletePasajero(@PathVariable Long id, UsuarioSesion usuario) {
        usuario.exigirAdmin();
        pasajeroService.borrar(id);
        return ResponseEntity.noContent().build();
    }

    //***EXTRAS***
    //PATCH /pasajeros/id/estado  body: {"activo": false}
    @PatchMapping("{id}/estado")
    public ResponseEntity<PasajeroResponseDTO> patchEstado(
            @PathVariable Long id,
            @Valid @RequestBody EstadoDTO dto,
            UsuarioSesion usuario
    ) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(pasajeroService.cambiarEstado(id, dto.getActivo()));
    }

    //GET /pasajeros/id/validar
    //devuelve true si el pasajero existe y esta activo (lo llama ms-viajes, sin sesion)
    @GetMapping("{id}/validar")
    public ResponseEntity<Boolean> validar(@PathVariable Long id) {
        return ResponseEntity.ok(pasajeroService.validarPasajero(id));
    }

    //GET /pasajeros/activos?pagina=0&tamano=100
    @GetMapping("activos")
    public ResponseEntity<List<PasajeroResponseDTO>> getActivos(
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "100") @Min(1) @Max(200) int tamano,
            UsuarioSesion usuario
    ) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(pasajeroService.mostrarActivos(pagina, tamano));
    }

    //GET /pasajeros/empresa/{empresa}?pagina=0&tamano=100  (busqueda parcial, sin distinguir mayusculas)
    @GetMapping("empresa/{empresa}")
    public ResponseEntity<List<PasajeroResponseDTO>> getPorEmpresa(
            @PathVariable String empresa,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "100") @Min(1) @Max(200) int tamano,
            UsuarioSesion usuario
    ) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(pasajeroService.mostrarPorEmpresa(empresa, pagina, tamano));
    }
}
