package com.belmonte.ms_pasajeros.config;

import com.belmonte.ms_pasajeros.model.Pasajero;
import com.belmonte.ms_pasajeros.repository.PasajeroRepository;
import lombok.extern.slf4j.Slf4j;
import net.datafaker.Faker;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Carga datos 100% sintéticos (el anexo prohíbe usar datos reales).
 * Solo corre en el perfil "dev" y únicamente si la tabla está vacía.
 */
@Slf4j
@Configuration
@Profile("dev")
public class DataInitializer {

    @Bean
    CommandLineRunner cargarPasajeros(PasajeroRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }

            Faker faker = new Faker(Locale.forLanguageTag("es"));
            //15 empresas distintas que se reparten entre los 100 pasajeros
            Set<String> nombresEmpresas = new LinkedHashSet<>();
            while (nombresEmpresas.size() < 15) {
                nombresEmpresas.add(faker.company().name());
            }
            List<String> empresas = new ArrayList<>(nombresEmpresas);

            List<Pasajero> pasajeros = new ArrayList<>();

            //Los primeros 13 son los mismos pasajeros que usa la app Android (DataP y DataViajes).
            //El 1 es la cuenta de prueba pasajero@belmonte.cl (mismo email que en ms-auth).
            String[][] deLaApp = {
                    {"David Patricio Hernandez Valenzuela", "pasajero@belmonte.cl", "+56 9 1234 5678"},
                    {"Matías Castro", "pasajero2@ejemplo.test", "+56 9 5555 1002"},
                    {"Andrés Lira", "pasajero3@ejemplo.test", "+56 9 5555 1003"},
                    {"Isabel Mora", "pasajero4@ejemplo.test", "+56 9 5555 1004"},
                    {"Paula Díaz", "pasajero5@ejemplo.test", "+56 9 5555 1006"},
                    {"Diego Fuentes", "pasajero6@ejemplo.test", "+56 9 7766 5544"},
                    {"Lucía Paredes", "pasajero7@ejemplo.test", "+56 9 5555 1007"},
                    {"Ana Soto", "pasajero8@ejemplo.test", "+56 9 5555 1008"},
                    {"Tomás Herrera", "pasajero9@ejemplo.test", "+56 9 5555 1009"},
                    {"Felipe Ortiz", "pasajero10@ejemplo.test", "+56 9 5555 1010"},
                    {"Sofía Lagos", "pasajero11@ejemplo.test", "+56 9 5555 1011"},
                    {"Valentina Rojas", "pasajero12@ejemplo.test", "+56 9 5555 1001"},
                    {"Camila Reyes", "pasajero13@ejemplo.test", "+56 9 5555 1005"}
            };
            for (String[] p : deLaApp) {
                pasajeros.add(new Pasajero(null, p[0], p[1], p[2], empresas.get(0), true));
            }

            //el resto se genera al azar (ids 14..100)
            for (int i = deLaApp.length + 1; i <= 100; i++) {
                pasajeros.add(new Pasajero(
                        null,
                        faker.name().fullName(),
                        "pasajero" + i + "@ejemplo.test",
                        "+5699" + faker.number().digits(7),
                        empresas.get(faker.number().numberBetween(0, empresas.size())),
                        true
                ));
            }
            repository.saveAll(pasajeros);
            log.info(">>> {} pasajeros sintéticos cargados", repository.count());
        };
    }
}
