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
│   │   ├── service/
│   │   │   └── TaskService.java       # Servicio con lógica de negocio
│   │   ├── scheduler/
│   │   │   └── TaskScheduler.java     # Job de Scheduler programado
│   │   └── resource/
│   │       └── TaskResource.java      # Endpoints REST
│   └── resources/
│       └── application.properties     # Configuración
└── test/
    └── java/com/compartamos/scheduler/
        └── resource/
            └── TaskResourceTest.java  # Pruebas de integración
```

## Arquitectura

El proyecto sigue una arquitectura en capas con separación de responsabilidades:

```
TaskResource (REST) ──┐
                      ├──> TaskScheduler ──> TaskService
TaskScheduler (@Scheduled) ─┘
```

- **TaskResource**: Capa de presentación (REST endpoints)
- **TaskScheduler**: Punto de entrada para el procesamiento programado y manual
- **TaskService**: Lógica de negocio reutilizable

## Características Principales

### 1. Entidad Task

La entidad `Task` extiende `PanacheEntityBase` y contiene:
- `id` (Long): Identificador único
- `description` (String): Descripción de la tarea
- `completed` (boolean): Estado de completitud

### 2. TaskService

Servicio que encapsula toda la lógica de negocio:
- `processUncompletedTasks()`: Procesa tareas no completadas (busca, selecciona una al azar y la marca como completada)
- `getUncompletedTasks()`: Obtiene todas las tareas no completadas
- `createTask(String description)`: Crea una nueva tarea

**Punto clave**: Toda la lógica de Panache está envuelta en `Panache.withTransaction()` para garantizar que las operaciones se realicen en la misma sesión/transacción de la base de datos, evitando errores de "Detached Entity".

### 3. TaskScheduler

El scheduler implementa un método `@Scheduled(every = "10s")` que:
- Se ejecuta automáticamente cada 10 segundos
- Delega el procesamiento al `TaskService`
- Actúa como punto de entrada único para el procesamiento de tareas

### 4. TaskResource

Endpoints REST reactivos:
- `POST /tasks`: Crea una nueva tarea
- `GET /tasks/uncompleted`: Obtiene todas las tareas no completadas
- `POST /tasks/process`: Ejecuta manualmente el job de procesamiento de tareas

Todos los métodos delegan al servicio correspondiente, manteniendo la separación de responsabilidades.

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

### Ejecutar Job de Procesamiento Manualmente

```bash
curl -X POST http://localhost:8080/tasks/process
```

Este endpoint ejecuta el mismo método que el scheduler programado, permitiendo ejecutar el procesamiento de tareas de manera manual cuando sea necesario.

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

**TaskService (Lógica de Negocio):**
```java
@ApplicationScoped
public class TaskService {
    
    public Uni<Void> processUncompletedTasks() {
        return Panache.withTransaction(() -> 
            Task.<Task>find("completed = false")
                    .list()
                    .onItem()
                    .transformToUni(tasks -> {
                        // Procesar tareas dentro de la misma transacción
                        Task randomTask = tasks.get(random.nextInt(tasks.size()));
                        randomTask.completed = true;
                        return randomTask.<Task>persistAndFlush().replaceWithVoid();
                    })
        );
    }
}
```

**TaskScheduler (Punto de Entrada):**
```java
@ApplicationScoped
public class TaskScheduler {
    
    @Inject
    TaskService taskService;
    
    @Scheduled(every = "10s")
    public Uni<Void> processUncompletedTasks() {
        return taskService.processUncompletedTasks();
    }
}
```

**TaskResource (Endpoint Manual):**
```java
@Path("/tasks")
public class TaskResource {
    
    @Inject
    TaskScheduler taskScheduler;
    
    @POST
    @Path("/process")
    public Uni<Response> triggerProcessJob() {
        return taskScheduler.processUncompletedTasks()
                .onItem()
                .transform(v -> Response.ok().build());
    }
}
```

## Pruebas

Las pruebas de integración utilizan `@QuarkusTest` y prueban:
- Creación de tareas
- Obtención de tareas no completadas
- Validación de datos de entrada

## Notas

- El scheduler se ejecuta cada 10 segundos automáticamente
- El procesamiento también puede ejecutarse manualmente mediante el endpoint `POST /tasks/process`
- Las operaciones de base de datos son completamente reactivas
- El proyecto está configurado para usar PostgreSQL DevServices en desarrollo
- La arquitectura separa responsabilidades: Resource → Scheduler → Service, facilitando el mantenimiento y las pruebas



