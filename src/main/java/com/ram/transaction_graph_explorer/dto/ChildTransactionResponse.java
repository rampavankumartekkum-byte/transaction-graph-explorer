package com.ram.transaction_graph_explorer.dto;

import com.ram.transaction_graph_explorer.model.NodeTransaction;

import java.util.List;

public record ChildTransactionResponse(
        NodeSummaryResponse node,
        List<NodeTransaction> transactions
) {
}