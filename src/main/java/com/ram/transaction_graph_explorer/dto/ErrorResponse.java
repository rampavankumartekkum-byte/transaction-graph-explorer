package com.ram.transaction_graph_explorer.dto;

public record ErrorResponse(
        String error,
        String message
) {
}