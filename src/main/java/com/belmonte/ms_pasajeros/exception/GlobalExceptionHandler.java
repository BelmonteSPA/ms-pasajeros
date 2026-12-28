package com.belmonte.ms_pasajeros.exception;

import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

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

    //400 - falta el cuerpo o el JSON esta mal formado
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleJsonInvalido(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(mensaje("El cuerpo de la peticion falta o no es valido"));
    }

    //400 - un dato de la ruta o de los parametros no es del tipo esperado (ej: /pasajeros/hola)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> handleTipoInvalido(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.badRequest().body(mensaje("Valor no valido para '" + ex.getName() + "'"));
    }

    //400 - parametros fuera de rango (pagina, tamano)
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Map<String, String>> handleParametros(HandlerMethodValidationException ex) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(resultado -> errores.put(
                resultado.getMethodParameter().getParameterName(),
                "Valor fuera de rango: " + resultado.getArgument()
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
