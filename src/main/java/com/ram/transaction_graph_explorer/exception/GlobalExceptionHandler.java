package com.ram.transaction_graph_explorer.exception;

import com.ram.transaction_graph_explorer.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(GraphNodeNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNodeNotFound(
            GraphNodeNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(
                        "NODE_NOT_FOUND",
                        exception.getMessage()
                ));
    }

    @ExceptionHandler(InvalidDepthException.class)
    public ResponseEntity<ErrorResponse> handleInvalidDepth(
            InvalidDepthException exception) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(
                        "INVALID_MAX_DEPTH",
                        exception.getMessage()
                ));
    }

    @ExceptionHandler(CycleDetectedException.class)
    public ResponseEntity<ErrorResponse> handleCycle(
            CycleDetectedException exception) {

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse(
                        "GRAPH_CYCLE_DETECTED",
                        exception.getMessage()
                ));
    }
}