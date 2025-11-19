package com.compartamos.scheduler.service;

import java.util.List;
import java.util.Random;

import jakarta.enterprise.context.ApplicationScoped;

import org.jboss.logging.Logger;

import com.compartamos.scheduler.entity.Task;

import io.quarkus.hibernate.reactive.panache.Panache;
import io.smallrye.mutiny.Uni;

/**
 * Servicio que encapsula la lógica de negocio para el procesamiento de tareas.
 * 
 * Este servicio contiene la lógica de negocio que puede ser reutilizada
 * tanto por el scheduler como por otros componentes del sistema.
 */
@ApplicationScoped
public class TaskService {

    private static final Logger LOG = Logger.getLogger(TaskService.class);
    private final Random random = new Random();

    /**
     * Procesa las tareas no completadas.
     * 
     * Busca todas las tareas no completadas, registra el total encontrado,
     * y marca una de ellas al azar como completada.
     * 
     * IMPORTANTE: Toda la lógica de Panache está envuelta en un contexto
     * transaccional reactivo usando Panache.withTransaction() para garantizar
     * que las operaciones se realicen en la misma sesión/transacción de la BD.
     * 
     * @return Uni<Void> que completa cuando el procesamiento termina
     */
    public Uni<Void> processUncompletedTasks() {
        LOG.info("Iniciando procesamiento de tareas no completadas...");

        // Envolver toda la lógica de Panache en un contexto transaccional reactivo
        return Panache.withTransaction(() -> 
            // Buscar todas las tareas no completadas
            Task.<Task>find("completed = false")
                    .list()
                    .onItem()
                    .transformToUni(tasks -> {
                        int totalUncompleted = tasks.size();
                        LOG.infof("Total de tareas no completadas encontradas: %d", totalUncompleted);

                        if (tasks.isEmpty()) {
                            LOG.info("No hay tareas pendientes para procesar.");
                            return Uni.createFrom().voidItem();
                        }

                        // Seleccionar una tarea al azar
                        Task randomTask = tasks.get(random.nextInt(tasks.size()));
                        LOG.infof("Marcando tarea como completada: ID=%d, Description=%s", 
                                randomTask.id, randomTask.description);

                        // Marcar como completada y persistir
                        randomTask.completed = true;
                        return randomTask.<Task>persistAndFlush()
                                .onItem()
                                .invoke(task -> LOG.infof("Tarea completada exitosamente: ID=%d", task.id))
                                .replaceWithVoid();
                    })
        )
        .onFailure()
        .invoke(throwable -> LOG.errorf(throwable, "Error al procesar tareas: %s", throwable.getMessage()));
    }

    /**
     * Obtiene todas las tareas no completadas.
     * 
     * @return Uni<List<Task>> con la lista de tareas no completadas
     */
    public Uni<List<Task>> getUncompletedTasks() {
        return Panache.withTransaction(() -> 
            Task.<Task>find("completed = false").list()
        );
    }

    /**
     * Crea una nueva tarea.
     * 
     * @param description Descripción de la tarea
     * @return Uni<Task> con la tarea creada
     */
    public Uni<Task> createTask(String description) {
        Task newTask = new Task(description);
        return Panache.withTransaction(() -> newTask.<Task>persistAndFlush());
    }
}

