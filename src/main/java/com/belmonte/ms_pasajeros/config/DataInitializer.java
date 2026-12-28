package com.belmonte.ms_pasajeros.config;

import com.belmonte.ms_pasajeros.model.Pasajero;
import com.belmonte.ms_pasajeros.repository.PasajeroRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.ArrayList;
import java.util.List;

/**
 * Carga 100 pasajeros inventados (el anexo prohíbe usar datos reales).
 * Solo corre en el perfil "dev" y únicamente si la tabla está vacía.
 * Su id es su posición en la lista, y con ese id los usan ms-auth, ms-viajes y ms-reclamos: no cambiar el orden.
 */
@Slf4j
@Configuration
@Profile("dev")
public class DataInitializer {
    private static final int TOTAL = 100;

    //los 13 primeros son los de la app Android, con su mismo telefono (DataP y DataViajes)
    private static final String[][] DE_LA_APP = {
            {"David Patricio Hernandez Valenzuela", "+56 9 1234 5678"},
            {"Matías Castro", "+56 9 5555 1002"},
            {"Andrés Lira", "+56 9 5555 1003"},
            {"Isabel Mora", "+56 9 5555 1004"},
            {"Paula Díaz", "+56 9 5555 1006"},
            {"Diego Fuentes", "+56 9 7766 5544"},
            {"Lucía Paredes", "+56 9 5555 1007"},
            {"Ana Soto", "+56 9 5555 1008"},
            {"Tomás Herrera", "+56 9 5555 1009"},
            {"Felipe Ortiz", "+56 9 5555 1010"},
            {"Sofía Lagos", "+56 9 5555 1011"},
            {"Valentina Rojas", "+56 9 5555 1001"},
            {"Camila Reyes", "+56 9 5555 1005"}
    };

    //los demas combinan un nombre y un apellido: ninguno se repite
    private static final List<String> NOMBRES = List.of(
            "Antonia", "Benjamín", "Catalina", "Emilio", "Florencia",
            "Gabriel", "Josefa", "Ignacio", "Martina", "Vicente"
    );
    private static final List<String> APELLIDOS = List.of(
            "Aguilera", "Bustos", "Cáceres", "Donoso", "Escobar",
            "Farías", "Gallardo", "Hidalgo", "Inostroza", "Leiva"
    );

    //se repiten entre los pasajeros, para que la busqueda por empresa devuelva varios
    private static final List<String> EMPRESAS = List.of(
            "Viña Los Aromos", "Minera Quebrada Alta", "Hotel Mirador", "Constructora Lenga",
            "Consultora Austral", "Laboratorio Boldo", "Seguros Cordillera", "Exportadora del Valle"
    );

    @Bean
    CommandLineRunner cargarPasajeros(PasajeroRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            List<Pasajero> pasajeros = new ArrayList<>();
            for (int id = 1; id <= TOTAL; id++) {
                boolean esDeLaApp = id <= DE_LA_APP.length;
                Pasajero pasajero = new Pasajero();
                pasajero.setNombre(esDeLaApp
                        ? DE_LA_APP[id - 1][0]
                        : NOMBRES.get(id % 10) + " " + APELLIDOS.get(id / 10 % 10));
                pasajero.setTelefono(esDeLaApp ? DE_LA_APP[id - 1][1] : "+56 9 5555 " + (3000 + id));
                //el 1 es la cuenta de prueba pasajero@belmonte.cl (mismos emails que en ms-auth)
                pasajero.setEmail(id == 1 ? "pasajero@belmonte.cl" : "pasajero" + id + "@ejemplo.test");
                pasajero.setEmpresa(EMPRESAS.get(id % EMPRESAS.size()));
                pasajeros.add(pasajero);
            }
            repository.saveAll(pasajeros);
            log.info(">>> {} pasajeros sintéticos cargados", repository.count());
        };
    }
}
