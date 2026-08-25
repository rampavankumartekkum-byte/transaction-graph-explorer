package com.ram.transaction_graph_explorer.dto;

public record NodeSummaryResponse(
        String id,
        String parentId,
        String name,
        String accountNumber,
        int level,
        boolean isRoot,
        boolean isLeaf
) {
}