package com.compartamos.scheduler.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import io.quarkus.hibernate.reactive.panache.PanacheEntityBase;

/**
 * Entidad Task que representa una tarea en el sistema.
 * Utiliza Hibernate Reactive Panache para operaciones de base de datos reactivas.
 */
@Entity
@Table(name = "tasks")
public class Task extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public String description;

    @Column(nullable = false)
    public boolean completed = false;

    // Constructor por defecto requerido por JPA
    public Task() {
    }

    // Constructor con descripción
    public Task(String description) {
        this.description = description;
        this.completed = false;
    }

    // Constructor completo
    public Task(String description, boolean completed) {
        this.description = description;
        this.completed = completed;
    }

    @Override
    public String toString() {
        return "Task{" +
                "id=" + id +
                ", description='" + description + '\'' +
                ", completed=" + completed +
                '}';
    }
}



