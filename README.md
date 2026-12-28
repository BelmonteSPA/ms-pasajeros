# Belmonte SpA - Microservicio de Pasajeros (ms-pasajeros)

[![CI](https://github.com/BelmonteSPA/ms-pasajeros/actions/workflows/ci.yml/badge.svg)](https://github.com/BelmonteSPA/ms-pasajeros/actions/workflows/ci.yml)

Guarda la ficha de cada pasajero: nombre, contacto y empresa. No depende de otros microservicios, pero otros dependen de
él: `ms-auth` crea la ficha cuando alguien se registra en la app, y `ms-viajes` comprueba al pasajero antes de aceptar un
viaje.

## Tecnologías

- Java 25 / Spring Boot 4.0.6
- MySQL + Spring Data JPA, migraciones con Flyway
- Spring Cloud (cliente Eureka, desactivado por ahora)
- JUnit 5, MockMvc, Mockito y H2 para las pruebas

## Reglas de negocio

- El email es único y se guarda en minúsculas, igual que en `ms-auth`.
- Un pasajero suspendido no puede pedir viajes.
- Eliminar a un pasajero borra sus datos personales y conserva su id, porque sus viajes y reclamos lo siguen necesitando.
  Queda como "Pasajero eliminado" y no se puede deshacer.
- Si dos administradores cambian la misma ficha a la vez, gana el primero y el otro recibe 409 (bloqueo optimista con
  `@Version`).

## Endpoints (`/api/v1/pasajeros`)

Puerto: `8082`. Desde la app se llega siempre por el api-gateway (`8090`).

| Método | Ruta | Quién | Descripción |
|---|---|---|---|
| GET | `/?pagina=0&tamano=100` | Administrador | Lista los pasajeros, por páginas (máximo 200) |
| GET | `/activos` | Administrador | Pasajeros activos, por páginas |
| GET | `/empresa/{empresa}` | Administrador | Busca por una parte del nombre de la empresa, por páginas |
| GET | `/{id}` | Ese pasajero o administrador | Ficha completa |
| GET | `/{id}` | Otros microservicios, sin sesión | Solo id, nombre y teléfono |
| GET | `/{id}/validar` | Otros microservicios | `true` si está activo |
| POST | `/` | Administrador, o `ms-auth` sin sesión | Crea una ficha (nace activa) |
| PUT | `/{id}` | Administrador | Edita la ficha (conserva el estado) |
| PATCH | `/{id}/estado` | Administrador | Habilita o suspende: `{"activo": false}` |
| DELETE | `/{id}` | Administrador | Borra los datos personales y conserva el id |

Ejemplo de `POST`:

```json
{
  "nombre": "Ana Prueba",
  "email": "ana@ejemplo.test",
  "telefono": "+56 9 5555 1002",
  "empresa": "Empresa Test"
}
```

## Seguridad

**Cada pasajero ve solo su ficha.** El api-gateway valida el JWT, descarta las cabeceras `X-User-*` que envíe el cliente
y pone las del token. Este servicio las lee y vuelve a comprobar el rol y el id. Antes, un pasajero podía ver el email, el
teléfono y la empresa de cualquier otro cambiando el id.

**Los otros microservicios reciben lo mínimo.** Llaman directo, sin pasar por el gateway, y obtienen solo el nombre y el
teléfono. El email y la empresa no salen de aquí.

**Una suspensión no se pierde.** Antes, si un administrador suspendía a un pasajero mientras otro editaba su ficha, podía
quedar habilitado de nuevo. Además, `PATCH /estado` alternaba el valor, así que suspenderlo dos veces lo habilitaba. Ahora
recibe el valor final y `@Version` rechaza el cambio que llega tarde.

**Los datos eliminados no vuelven.** La misma protección evita que una edición a medio hacer los escriba otra vez.

### Límites conocidos

- El servicio confía en las cabeceras del gateway, y una petición sin ellas puede crear una ficha. Por eso el puerto 8082
  no se debe publicar en un entorno real.
- Suspender o eliminar una ficha no cierra la cuenta: hay que suspenderla también en `ms-auth`.

## Errores

| Código | Cuándo |
|---|---|
| 400 | Datos inválidos, falta el cuerpo de la petición o la página está fuera de rango |
| 401 | La petición no trae los datos del usuario |
| 403 | La acción es del administrador, o la ficha es de otro pasajero |
| 404 | El pasajero no existe |
| 409 | Email repetido, o cambio simultáneo |

## Ejecutar

1. Iniciar MySQL (la base `db_pasajeros` se crea sola).
2. En Windows, `.\mvnw.cmd spring-boot:run`. En Linux o Mac, `./mvnw spring-boot:run`.

El perfil `dev` viene activo y carga 100 pasajeros inventados si la tabla está vacía. Sus ids calzan con los datos de
ejemplo de `ms-auth`, `ms-viajes` y `ms-reclamos`.

Variables opcionales: `DB_URL`, `DB_USER` y `DB_PASSWORD`.

## Pruebas

`.\mvnw.cmd verify` corre 26 pruebas y no necesita MySQL: usa H2 en memoria con las mismas migraciones de Flyway. Cubren
los permisos de cada rol, los datos que reciben los otros servicios, los registros repetidos, las suspensiones, los datos
eliminados y los cambios simultáneos.
