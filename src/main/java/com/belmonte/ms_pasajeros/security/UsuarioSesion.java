package com.belmonte.ms_pasajeros.security;

import com.belmonte.ms_pasajeros.exception.AccesoDenegadoException;

//Usuario que hace la peticion, segun las cabeceras que pone el api-gateway despues de validar el token.
//idReferencia: id del pasajero o conductor en su microservicio (null para el administrador)
public record UsuarioSesion(String rol, Long idReferencia) {

    public boolean esAdmin() {
        return "ADMIN".equals(rol);
    }

    public void exigirAdmin() {
        if (!esAdmin()) {
            throw new AccesoDenegadoException();
        }
    }

    //La ficha de un pasajero la ven solo ese pasajero y el administrador
    public void exigirPasajero(Long idPasajero) {
        boolean esElMismo = "PASAJERO".equals(rol) && idPasajero.equals(idReferencia);
        if (!esAdmin() && !esElMismo) {
            throw new AccesoDenegadoException();
        }
    }
}
