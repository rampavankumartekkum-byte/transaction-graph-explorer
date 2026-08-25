package com.ram.transaction_graph_explorer.dto;

import com.ram.transaction_graph_explorer.model.NodeTransaction;

import java.util.List;

public record GraphNodeResponse(
        NodeSummaryResponse node,
        List<NodeSummaryResponse> parentChain,
        List<NodeSummaryResponse> children,
        List<NodeTransaction> transactions,
        List<NodeTransaction> nextLevelTransactions,
        List<ChildrenTreeNode> childrenTree,
        List<AggregateLevelResponse> aggregatesByLevel
) {

    public record ChildrenTreeNode(
            NodeSummaryResponse node,
            List<NodeTransaction> transactions,
            List<ChildrenTreeNode> children
    ) {
    }
}