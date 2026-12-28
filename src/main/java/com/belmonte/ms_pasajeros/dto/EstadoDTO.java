package com.belmonte.ms_pasajeros.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//true = habilitado, false = suspendido
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EstadoDTO {

    @NotNull(message = "Indica si el pasajero queda activo (true o false)")
    private Boolean activo;
}
