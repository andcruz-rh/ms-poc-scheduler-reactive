package com.compartamos.scheduler.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;

import java.util.List;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import com.compartamos.scheduler.entity.Task;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

/**
 * Pruebas de integración para TaskResource.
 * 
 * Utiliza @QuarkusTest para iniciar el contenedor de Quarkus
 * y realizar pruebas end-to-end con DevServices.
 */
@QuarkusTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class TaskResourceTest {

    private static final String TASKS_ENDPOINT = "/tasks";
    private static final String UNCOMPLETED_TASKS_ENDPOINT = "/tasks/uncompleted";

    @Test
    @Order(1)
    public void testCreateTask() {
        TaskResource.TaskRequest request = new TaskResource.TaskRequest();
        request.setDescription("Tarea de prueba 1");

        given()
                .contentType(ContentType.JSON)
                .body(request)
                .when()
                .post(TASKS_ENDPOINT)
                .then()
                .statusCode(Response.Status.CREATED.getStatusCode())
                .body("id", notNullValue())
                .body("description", is("Tarea de prueba 1"))
                .body("completed", is(false));
    }

    @Test
    @Order(2)
    public void testCreateMultipleTasks() {
        // Crear varias tareas
        for (int i = 2; i <= 5; i++) {
            TaskResource.TaskRequest request = new TaskResource.TaskRequest();
            request.setDescription("Tarea de prueba " + i);

            given()
                    .contentType(ContentType.JSON)
                    .body(request)
                    .when()
                    .post(TASKS_ENDPOINT)
                    .then()
                    .statusCode(Response.Status.CREATED.getStatusCode())
                    .body("id", notNullValue())
                    .body("description", is("Tarea de prueba " + i))
                    .body("completed", is(false));
        }
    }

    @Test
    @Order(3)
    public void testGetUncompletedTasks() {
        given()
                .when()
                .get(UNCOMPLETED_TASKS_ENDPOINT)
                .then()
                .statusCode(Response.Status.OK.getStatusCode())
                .body("size()", is(5)); // Deberían existir 5 tareas no completadas
    }

    @Test
    @Order(4)
    public void testCreateTaskWithEmptyDescription() {
        TaskResource.TaskRequest request = new TaskResource.TaskRequest();
        request.setDescription("");

        given()
                .contentType(ContentType.JSON)
                .body(request)
                .when()
                .post(TASKS_ENDPOINT)
                .then()
                .statusCode(Response.Status.BAD_REQUEST.getStatusCode());
    }

    @Test
    @Order(5)
    public void testCreateTaskWithNullDescription() {
        TaskResource.TaskRequest request = new TaskResource.TaskRequest();
        request.setDescription(null);

        given()
                .contentType(ContentType.JSON)
                .body(request)
                .when()
                .post(TASKS_ENDPOINT)
                .then()
                .statusCode(Response.Status.BAD_REQUEST.getStatusCode());
    }
}

