package com.ram.transaction_graph_explorer.exception;

public class CycleDetectedException extends RuntimeException {

    public CycleDetectedException(String message) {
        super(message);
    }
}