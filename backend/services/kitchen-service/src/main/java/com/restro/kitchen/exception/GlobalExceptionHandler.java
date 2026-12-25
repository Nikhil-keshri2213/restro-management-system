
package com.restro.kitchen.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<ApiErrorResponse> handleIllegalArgument(
                        IllegalArgumentException exception) {

                ApiErrorResponse response = new ApiErrorResponse(
                                Instant.now(),
                                HttpStatus.BAD_REQUEST.value(),
                                "Bad Request",
                                exception.getMessage());

                return ResponseEntity.badRequest().body(response);
        }

        public record ApiErrorResponse(
                        Instant timestamp,
                        int status,
                        String error,
                        String message) {
        }

        @ExceptionHandler(KitchenTicketNotFoundException.class)
        public ResponseEntity<ApiErrorResponse> handleTicketNotFound(
                        KitchenTicketNotFoundException exception) {

                ApiErrorResponse response = new ApiErrorResponse(
                                Instant.now(),
                                HttpStatus.NOT_FOUND.value(),
                                "Not Found",
                                exception.getMessage());

                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        @ExceptionHandler(ExternalServiceException.class)
        public ResponseEntity<ApiErrorResponse> handleExternalService(
                        ExternalServiceException exception) {

                ApiErrorResponse response = new ApiErrorResponse(
                                Instant.now(),
                                HttpStatus.SERVICE_UNAVAILABLE.value(),
                                "Service Unavailable",
                                exception.getMessage());

                return ResponseEntity
                                .status(HttpStatus.SERVICE_UNAVAILABLE)
                                .body(response);
        }

}
