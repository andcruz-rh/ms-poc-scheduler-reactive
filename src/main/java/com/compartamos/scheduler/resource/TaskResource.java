package com.compartamos.scheduler.resource;

import java.util.List;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponses;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import com.compartamos.scheduler.entity.Task;
import com.compartamos.scheduler.scheduler.TaskScheduler;

import io.quarkus.hibernate.reactive.panache.Panache;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;

/**
 * Recurso REST para gestionar tareas.
 * 
 * Todos los métodos son reactivos y utilizan transacciones explícitas
 * con Panache.withTransaction() para garantizar el manejo correcto de
 * la sesión de Hibernate Reactive.
 */
@Path("/tasks")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Tasks", description = "API para gestionar tareas")
public class TaskResource {

    @Inject
    TaskScheduler taskScheduler;

    /**
     * Crea una nueva tarea.
     * 
     * @param taskRequest Objeto con la descripción de la tarea
     * @return La tarea creada
     */
    @POST
    @Operation(
        summary = "Crear una nueva tarea",
        description = "Crea una nueva tarea con la descripción proporcionada"
    )
    @APIResponses({
        @APIResponse(
            responseCode = "200",
            description = "Tarea creada exitosamente",
            content = @Content(schema = @Schema(implementation = Task.class))
        ),
        @APIResponse(
            responseCode = "400",
            description = "Solicitud inválida"
        )
    })
    public Uni<Response> createTask(TaskRequest taskRequest) {
        if (taskRequest == null || taskRequest.getDescription() == null || taskRequest.getDescription().trim().isEmpty()) {
            return Uni.createFrom().item(Response.status(Response.Status.BAD_REQUEST)
                    .entity("La descripción de la tarea es requerida")
                    .build());
        }

        Task newTask = new Task(taskRequest.getDescription());

        // Usar withTransaction para garantizar que la persistencia se realice en una transacción
        return Panache.withTransaction(() -> newTask.<Task>persistAndFlush())
                .onItem()
                .transform(task -> Response.status(Response.Status.CREATED)
                        .entity(task)
                        .build());
    }

    /**
     * Obtiene todas las tareas no completadas.
     * 
     * @return Lista de tareas no completadas
     */
    @GET
    @Path("/uncompleted")
    @Operation(
        summary = "Obtener tareas no completadas",
        description = "Retorna todas las tareas que aún no han sido completadas"
    )
    @APIResponse(
        responseCode = "200",
        description = "Lista de tareas no completadas",
        content = @Content(schema = @Schema(implementation = Task.class))
    )
    public Uni<List<Task>> getUncompletedTasks() {
        // Usar withTransaction para garantizar que la consulta se realice en una transacción
        return Panache.withTransaction(() -> 
            Task.<Task>find("completed = false").list()
        );
    }

    /**
     * Ejecuta manualmente el job de procesamiento de tareas.
     * 
     * @return Respuesta indicando que el procesamiento fue iniciado
     */
    @POST
    @Path("/process")
    @Operation(
        summary = "Ejecutar job de procesamiento manualmente",
        description = "Ejecuta el job que procesa tareas no completadas de manera manual"
    )
    @APIResponse(
        responseCode = "200",
        description = "Procesamiento iniciado exitosamente"
    )
    public Uni<Response> triggerProcessJob() {
        return taskScheduler.processUncompletedTasks()
                .onItem()
                .transform(v -> Response.ok()
                        .entity("{\"message\": \"Procesamiento de tareas iniciado\"}")
                        .build())
                .onFailure()
                .recoverWithItem(throwable -> Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                        .entity("{\"error\": \"" + throwable.getMessage() + "\"}")
                        .build());
    }

    /**
     * Clase interna para recibir las solicitudes de creación de tareas.
     */
    public static class TaskRequest {
        private String description;

        public TaskRequest() {
        }

        public TaskRequest(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }
    }
}

