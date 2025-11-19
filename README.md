# MS POC Scheduler Reactive

Proyecto Quarkus que demuestra la implementación de un **Job de Scheduler** que realiza operaciones de base de datos utilizando **Hibernate ORM con Reactive Panache**.

## Objetivo

Este proyecto muestra la manera correcta de ejecutar lógica de Panache Reactivo dentro del método `@Scheduled` para **evitar errores de 'Detached Entity'** y asegurar un manejo transaccional adecuado.

## Tecnologías Utilizadas

- **Quarkus 3.20.2.SP1-redhat-00003**
- **Hibernate Reactive Panache**
- **PostgreSQL** (DevServices)
- **Quarkus Scheduler**
- **RESTEasy Reactive**
- **SmallRye OpenAPI**

## Estructura del Proyecto

```
src/
├── main/
│   ├── java/com/compartamos/scheduler/
│   │   ├── entity/
│   │   │   └── Task.java              # Entidad Panache Reactiva
│   │   ├── scheduler/
│   │   │   └── TaskScheduler.java     # Job de Scheduler
│   │   └── resource/
│   │       └── TaskResource.java      # Endpoints REST
│   └── resources/
│       └── application.properties     # Configuración
└── test/
    └── java/com/compartamos/scheduler/
        └── resource/
            └── TaskResourceTest.java  # Pruebas de integración
```

## Características Principales

### 1. Entidad Task

La entidad `Task` extiende `PanacheEntityBase` y contiene:
- `id` (Long): Identificador único
- `description` (String): Descripción de la tarea
- `completed` (boolean): Estado de completitud

### 2. TaskScheduler

El scheduler implementa un método `@Scheduled(every = "10s")` que:
- Busca todas las tareas no completadas
- Registra el total encontrado
- Marca una de ellas al azar como completada

**Punto clave**: Toda la lógica de Panache está envuelta en `Panache.withTransaction()` para garantizar que las operaciones se realicen en la misma sesión/transacción de la base de datos, evitando errores de "Detached Entity".

### 3. TaskResource

Endpoints REST reactivos:
- `POST /tasks`: Crea una nueva tarea
- `GET /tasks/uncompleted`: Obtiene todas las tareas no completadas

Ambos métodos utilizan `Panache.withTransaction()` para garantizar el manejo transaccional correcto.

## Ejecución

### Modo Desarrollo

```bash
./mvnw quarkus:dev
```

El proyecto se ejecutará en `http://localhost:8080`

### Ejecutar Pruebas

```bash
./mvnw test
```

## Endpoints Disponibles

### Crear Tarea

```bash
curl -X POST http://localhost:8080/tasks \
  -H "Content-Type: application/json" \
  -d '{"description": "Mi nueva tarea"}'
```

### Obtener Tareas No Completadas

```bash
curl http://localhost:8080/tasks/uncompleted
```

### Documentación OpenAPI

La documentación de la API está disponible en:
- Swagger UI: `http://localhost:8080/q/swagger-ui`
- OpenAPI JSON: `http://localhost:8080/q/openapi`

## Configuración

El proyecto utiliza **PostgreSQL DevServices**, que automáticamente:
- Inicia un contenedor PostgreSQL
- Configura la conexión
- Crea el esquema de base de datos

La configuración se encuentra en `src/main/resources/application.properties`.

## Aspectos Técnicos Importantes

### Manejo Transaccional Reactivo

El uso de `Panache.withTransaction()` es **crítico** cuando se trabaja con:
- Métodos `@Scheduled` que realizan operaciones de base de datos
- Operaciones que requieren múltiples queries en la misma transacción
- Evitar errores de "Detached Entity"

### Ejemplo de Uso Correcto

```java
@Scheduled(every = "10s")
Uni<Void> processTasks() {
    return Panache.withTransaction(() -> {
        return Task.find("completed = false")
                .list()
                .onItem()
                .transformToUni(tasks -> {
                    // Procesar tareas dentro de la misma transacción
                    Task task = tasks.get(0);
                    task.completed = true;
                    return task.persistAndFlush().replaceWithVoid();
                });
    });
}
```

## Pruebas

Las pruebas de integración utilizan `@QuarkusTest` y prueban:
- Creación de tareas
- Obtención de tareas no completadas
- Validación de datos de entrada

## Notas

- El scheduler se ejecuta cada 10 segundos automáticamente
- Las operaciones de base de datos son completamente reactivas
- El proyecto está configurado para usar PostgreSQL DevServices en desarrollo



