package com.ram.transaction_graph_explorer.dto;

public record AggregateLevelResponse(
        int level,
        int nodeCount,
        int transactionCount,
        double totalAmount
) {
}