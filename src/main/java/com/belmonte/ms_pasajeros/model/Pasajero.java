package com.belmonte.ms_pasajeros.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "pasajeros")
public class Pasajero {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pasajero")
    private Long idPasajero;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(nullable = false, length = 150, unique = true)
    private String email;

    @Column(length = 20)
    private String telefono;

    @Column(length = 150)
    private String empresa;

    //true = puede pedir viajes
    @Column(nullable = false)
    private boolean activo = true;

    //lo maneja Hibernate: sube en cada cambio y, si otra persona guardo antes, rechaza el nuestro
    @Version
    @Column(nullable = false)
    private Long version;
}
