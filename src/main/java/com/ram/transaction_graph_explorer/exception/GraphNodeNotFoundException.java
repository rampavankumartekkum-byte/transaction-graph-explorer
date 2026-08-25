package com.ram.transaction_graph_explorer.exception;

public class GraphNodeNotFoundException extends RuntimeException {

    public GraphNodeNotFoundException(String id) {
        super("Graph node " + id + " does not exist");
    }
}