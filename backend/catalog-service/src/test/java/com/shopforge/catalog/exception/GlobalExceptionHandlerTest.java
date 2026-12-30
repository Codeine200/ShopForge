package com.shopforge.catalog.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class GlobalExceptionHandlerTest {

    @Test
    void shouldReturnNotFoundWhenResourceDoesNotExist() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        ResourceNotFoundException exception =
                new ResourceNotFoundException("Category not found");

        ResponseEntity<String> response =
                handler.handleResourceNotFound(exception);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Category not found", response.getBody());
    }

    @Test
    void shouldReturnConflictWhenResourceCannotBeModified() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        ResourceConflictException exception =
                new ResourceConflictException("Category has products");

        ResponseEntity<Void> response =
                handler.handleResourceConflict(exception);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNull(response.getBody());
    }

    @Test
    void shouldReturnBadRequestWhenIllegalArgumentIsThrown() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        IllegalArgumentException exception =
                new IllegalArgumentException("Invalid category ID");

        ResponseEntity<String> response =
                handler.handleIllegalArgument(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid category ID", response.getBody());
    }

    @Test
    void shouldReturnInternalServerErrorWhenUnexpectedExceptionOccurs() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        Exception exception = new RuntimeException("Database connection failed");

        ResponseEntity<String> response =
                handler.handleUnexpectedException(exception);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("An unexpected error occurred", response.getBody());
    }

    @Test
    void shouldReturnBadRequestWhenValidationFails() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        Object target = new Object();

        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(target, "categoryCreateRequest");

        bindingResult.addError(
                new FieldError(
                        "categoryCreateRequest",
                        "name",
                        "must not be blank"
                )
        );

        MethodArgumentNotValidException exception =
                new MethodArgumentNotValidException(null, bindingResult);

        ResponseEntity<String> response =
                handler.handleValidationException(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("name: must not be blank", response.getBody());
    }
}