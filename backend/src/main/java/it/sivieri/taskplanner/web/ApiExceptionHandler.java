package it.sivieri.taskplanner.web;

import it.sivieri.taskplanner.task.TaskNotFoundException;
import it.sivieri.taskplanner.task.TaskNotScheduledException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Tutti gli errori dell'API come ProblemDetail (application/problem+json). Estende
 * ResponseEntityExceptionHandler così escono nello stesso formato anche gli errori di Spring
 * (JSON malformato, parametro di tipo sbagliato, metodo non ammesso). Deve restare l'unico advice:
 * per "date=abc" Spring cerca un handler anche sulla causa (una IllegalArgumentException), e con due
 * advice vincerebbe il primo registrato invece del tipo esatto.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(TaskNotFoundException.class)
    ProblemDetail notFound(TaskNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(TaskNotScheduledException.class)
    ProblemDetail conflict(TaskNotScheduledException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}
