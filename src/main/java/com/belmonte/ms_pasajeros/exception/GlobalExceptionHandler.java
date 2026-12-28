package com.belmonte.ms_pasajeros.exception;

import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    //400 - errores de validacion del RequestDTO
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex
                .getBindingResult()
                .getFieldErrors()
                .forEach(error -> errores.put(
                        error.getField(),
                        error.getDefaultMessage()
                ));
        return ResponseEntity.badRequest().body(errores);
    }

    //401 - la peticion llego sin los datos del usuario
    @ExceptionHandler(SesionRequeridaException.class)
    public ResponseEntity<Map<String, String>> handleSesionRequerida(SesionRequeridaException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(mensaje(ex.getMessage()));
    }

    //403 - la accion es del administrador, o la ficha es de otro pasajero
    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<Map<String, String>> handleAccesoDenegado(AccesoDenegadoException ex) {
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(mensaje(ex.getMessage()));
    }

    //404 - recurso no encontrado
    @ExceptionHandler(PasajeroNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> handleNoEncontrado(PasajeroNoEncontradoException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(mensaje(ex.getMessage()));
    }

    //409 - email duplicado
    @ExceptionHandler(EmailDuplicadoException.class)
    public ResponseEntity<Map<String, String>> handleEmailDuplicado(EmailDuplicadoException ex) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(mensaje(ex.getMessage()));
    }

    //409 - dos cambios a la vez: gana el primero
    @ExceptionHandler({DataIntegrityViolationException.class, ConcurrencyFailureException.class})
    public ResponseEntity<Map<String, String>> handleCambioSimultaneo() {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(mensaje("Alguien hizo un cambio al mismo tiempo. Actualiza los datos del pasajero antes de reintentar"));
    }

    //400 - cualquier otra regla de negocio
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(mensaje(ex.getMessage()));
    }

    private Map<String, String> mensaje(String texto) {
        Map<String, String> error = new LinkedHashMap<>();
        error.put("error", texto);
        return error;
    }
}
