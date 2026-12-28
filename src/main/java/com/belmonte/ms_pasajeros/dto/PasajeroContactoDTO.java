package com.belmonte.ms_pasajeros.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//lo minimo que necesitan los otros microservicios: ni email ni empresa
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PasajeroContactoDTO {

    private Long id;
    private String nombre;
    private String telefono;
}
