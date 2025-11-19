package com.compartamos.scheduler.scheduler;

import java.util.Random;

import jakarta.enterprise.context.ApplicationScoped;

import org.jboss.logging.Logger;

import com.compartamos.scheduler.entity.Task;

import io.quarkus.hibernate.reactive.panache.Panache;
import io.quarkus.scheduler.Scheduled;
import io.smallrye.mutiny.Uni;

/**
 * Scheduler que procesa tareas pendientes de manera reactiva.
 * 
 * Este scheduler demuestra el uso correcto de Hibernate Reactive Panache
 * dentro de métodos @Scheduled, utilizando transacciones reactivas explícitas
 * para evitar errores de "Detached Entity".
 */
@ApplicationScoped
public class TaskScheduler {

    private static final Logger LOG = Logger.getLogger(TaskScheduler.class);
    private final Random random = new Random();

    /**
     * Job programado que se ejecuta cada 10 segundos.
     * 
     * Busca todas las tareas no completadas, registra el total encontrado,
     * y marca una de ellas al azar como completada.
     * 
     * IMPORTANTE: Toda la lógica de Panache está envuelta en un contexto
     * transaccional reactivo usando Panache.withTransaction() para garantizar
     * que las operaciones se realicen en la misma sesión/transacción de la BD.
     */
    @Scheduled(every = "10s")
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
}

