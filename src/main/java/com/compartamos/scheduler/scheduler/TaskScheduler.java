package com.compartamos.scheduler.scheduler;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import com.compartamos.scheduler.service.TaskService;

import io.quarkus.scheduler.Scheduled;
import io.smallrye.mutiny.Uni;

/**
 * Scheduler que ejecuta el procesamiento de tareas de manera programada.
 * 
 * Este scheduler delega la lógica de negocio al TaskService, siguiendo
 * el principio de separación de responsabilidades.
 */
@ApplicationScoped
public class TaskScheduler {

    @Inject
    TaskService taskService;

    /**
     * Job programado que se ejecuta cada 10 segundos.
     * 
     * Delega el procesamiento de tareas al TaskService que contiene
     * toda la lógica de negocio.
     */
    @Scheduled(every = "60s")
    public Uni<Void> processUncompletedTasks() {
        return taskService.processUncompletedTasks();
    }
}

