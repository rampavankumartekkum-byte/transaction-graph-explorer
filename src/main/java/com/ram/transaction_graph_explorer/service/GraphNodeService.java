package com.ram.transaction_graph_explorer.service;

import com.ram.transaction_graph_explorer.dto.AggregateLevelResponse;
import com.ram.transaction_graph_explorer.dto.ChildTransactionResponse;
import com.ram.transaction_graph_explorer.dto.GraphNodeResponse;
import com.ram.transaction_graph_explorer.dto.NodeSummaryResponse;
import com.ram.transaction_graph_explorer.exception.CycleDetectedException;
import com.ram.transaction_graph_explorer.exception.GraphNodeNotFoundException;
import com.ram.transaction_graph_explorer.exception.InvalidDepthException;
import com.ram.transaction_graph_explorer.model.GraphNode;
import com.ram.transaction_graph_explorer.model.NodeTransaction;
import com.ram.transaction_graph_explorer.repository.GraphNodeRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class GraphNodeService {

    private static final int DEFAULT_MAX_DEPTH = 1;
    private static final int MAX_ALLOWED_DEPTH = 10;

    private final GraphNodeRepository repository;

    public GraphNodeService(GraphNodeRepository repository) {
        this.repository = repository;
    }

    public GraphNodeResponse getNode(String id, Integer requestedMaxDepth) {

        GraphNode node = getRequiredNode(id);

        int maxDepth = requestedMaxDepth == null
                ? DEFAULT_MAX_DEPTH
                : requestedMaxDepth;

        validateMaxDepth(maxDepth);

        int level = calculateLevel(node);

        boolean isRoot = isRoot(node);
        List<GraphNode> directChildren = repository.findChildren(node.getId());

        boolean isLeaf = directChildren.isEmpty();

        NodeSummaryResponse nodeSummary =
                toSummary(node, level, isRoot, isLeaf);

        List<NodeSummaryResponse> parentChain =
                buildParentChain(node);

        List<NodeSummaryResponse> children =
                directChildren.stream()
                        .map(child -> toSummary(
                                child,
                                calculateLevel(child),
                                isRoot(child),
                                repository.findChildren(child.getId()).isEmpty()
                        ))
                        .toList();

        List<NodeTransaction> nextLevelTransactions =
                directChildren.stream()
                        .flatMap(child -> child.getTransactions().stream())
                        .toList();

        List<GraphNodeResponse.ChildrenTreeNode> childrenTree =
                maxDepth > 1
                        ? buildChildrenTree(node, maxDepth)
                        : Collections.emptyList();

        List<AggregateLevelResponse> aggregates =
                buildAggregates(node);

        return new GraphNodeResponse(
                nodeSummary,
                parentChain,
                children,
                node.getTransactions(),
                nextLevelTransactions,
                childrenTree,
                aggregates
        );
    }

    public List<ChildTransactionResponse> getChildrenTransactions(
            String id,
            Double minAmount,
            Double maxAmount,
            String txnType) {

        GraphNode node = getRequiredNode(id);

        int nodeLevel = calculateLevel(node);

        List<ChildTransactionResponse> result = new ArrayList<>();

        for (GraphNode child : repository.findChildren(id)) {

            List<NodeTransaction> filtered =
                    child.getTransactions()
                            .stream()
                            .filter(txn -> matchesAmount(
                                    txn,
                                    minAmount,
                                    maxAmount
                            ))
                            .filter(txn -> matchesType(txn, txnType))
                            .toList();

            result.add(new ChildTransactionResponse(
                    toSummary(
                            child,
                            nodeLevel + 1,
                            isRoot(child),
                            repository.findChildren(child.getId()).isEmpty()
                    ),
                    filtered
            ));
        }

        return result;
    }

    private GraphNode getRequiredNode(String id) {

        GraphNode node = repository.findById(id);

        if (node == null) {
            throw new GraphNodeNotFoundException(id);
        }

        return node;
    }

    private void validateMaxDepth(int maxDepth) {

        if (maxDepth < 0 || maxDepth > MAX_ALLOWED_DEPTH) {
            throw new InvalidDepthException(
                    "maxDepth must be between 0 and "
                            + MAX_ALLOWED_DEPTH
            );
        }
    }

    private boolean matchesAmount(
            NodeTransaction transaction,
            Double minAmount,
            Double maxAmount) {

        if (minAmount != null && transaction.getAmount() < minAmount) {
            return false;
        }

        if (maxAmount != null && transaction.getAmount() > maxAmount) {
            return false;
        }

        return true;
    }

    private boolean matchesType(
            NodeTransaction transaction,
            String txnType) {

        if (txnType == null || txnType.isBlank()) {
            return true;
        }

        return txnType.equalsIgnoreCase(transaction.getTxnType());
    }

    private boolean isRoot(GraphNode node) {

        if (node.getParentId() == null) {
            return true;
        }

        return !repository.exists(node.getParentId());
    }

    private int calculateLevel(GraphNode start) {

        if (isRoot(start)) {
            return 0;
        }

        int level = 0;

        Set<String> visited = new HashSet<>();

        GraphNode current = start;

        while (current.getParentId() != null) {

            if (!visited.add(current.getId())) {
                throw new CycleDetectedException(
                        "Cycle detected while calculating level for node "
                                + start.getId()
                );
            }

            GraphNode parent =
                    repository.findById(current.getParentId());

            if (parent == null) {
                return 0;
            }

            level++;
            current = parent;
        }

        return level;
    }

    private List<NodeSummaryResponse> buildParentChain(
            GraphNode node) {

        if (node.getParentId() == null) {
            return Collections.emptyList();
        }

        List<GraphNode> reversedChain = new ArrayList<>();

        Set<String> visited = new HashSet<>();

        GraphNode current = node;

        while (current.getParentId() != null) {

            if (!visited.add(current.getId())) {
                throw new CycleDetectedException(
                        "Cycle detected while building parentChain for node "
                                + node.getId()
                );
            }

            GraphNode parent =
                    repository.findById(current.getParentId());

            if (parent == null) {
                return Collections.emptyList();
            }

            reversedChain.add(parent);
            current = parent;
        }

        Collections.reverse(reversedChain);

        return reversedChain.stream()
                .map(parent -> toSummary(
                        parent,
                        calculateLevel(parent),
                        isRoot(parent),
                        repository.findChildren(parent.getId()).isEmpty()
                ))
                .toList();
    }

    private List<GraphNodeResponse.ChildrenTreeNode> buildChildrenTree(
            GraphNode root,
            int maxDepth) {

        Set<String> visited = new HashSet<>();
        visited.add(root.getId());

        return buildChildrenTreeRecursive(
                root,
                1,
                maxDepth,
                visited
        );
    }

    private List<GraphNodeResponse.ChildrenTreeNode>
    buildChildrenTreeRecursive(
            GraphNode parent,
            int currentDepth,
            int maxDepth,
            Set<String> visited) {

        if (currentDepth > maxDepth) {
            return Collections.emptyList();
        }

        List<GraphNodeResponse.ChildrenTreeNode> result =
                new ArrayList<>();

        for (GraphNode child : repository.findChildren(parent.getId())) {

            if (!visited.add(child.getId())) {
                throw new CycleDetectedException(
                        "Cycle detected while traversing children of node "
                                + parent.getId()
                );
            }

            List<GraphNodeResponse.ChildrenTreeNode> descendants =
                    buildChildrenTreeRecursive(
                            child,
                            currentDepth + 1,
                            maxDepth,
                            visited
                    );

            NodeSummaryResponse summary =
                    toSummary(
                            child,
                            calculateLevel(child),
                            isRoot(child),
                            repository.findChildren(child.getId()).isEmpty()
                    );

            result.add(
                    new GraphNodeResponse.ChildrenTreeNode(
                            summary,
                            child.getTransactions(),
                            descendants
                    )
            );

            visited.remove(child.getId());
        }

        return result;
    }

    private List<AggregateLevelResponse> buildAggregates(
            GraphNode root) {

        Map<Integer, AggregateAccumulator> accumulator =
                new LinkedHashMap<>();

        Set<String> visited = new HashSet<>();

        Deque<GraphNode> queue = new ArrayDeque<>();

        queue.add(root);
        visited.add(root.getId());

        while (!queue.isEmpty()) {

            GraphNode current = queue.removeFirst();

            int level = calculateLevel(current);

            AggregateAccumulator aggregate =
                    accumulator.computeIfAbsent(
                            level,
                            key -> new AggregateAccumulator()
                    );

            aggregate.nodeCount++;

            aggregate.transactionCount +=
                    current.getTransactions().size();

            aggregate.totalAmount +=
                    current.getTransactions()
                            .stream()
                            .mapToDouble(NodeTransaction::getAmount)
                            .sum();

            for (GraphNode child :
                    repository.findChildren(current.getId())) {

                if (!visited.add(child.getId())) {
                    throw new CycleDetectedException(
                            "Cycle detected while calculating aggregates "
                                    + "for node " + root.getId()
                    );
                }

                queue.addLast(child);
            }
        }

        return accumulator.entrySet()
                .stream()
                .map(entry -> new AggregateLevelResponse(
                        entry.getKey(),
                        entry.getValue().nodeCount,
                        entry.getValue().transactionCount,
                        entry.getValue().totalAmount
                ))
                .toList();
    }

    private NodeSummaryResponse toSummary(
            GraphNode node,
            int level,
            boolean isRoot,
            boolean isLeaf) {

        return new NodeSummaryResponse(
                node.getId(),
                node.getParentId(),
                node.getName(),
                node.getAccountNumber(),
                level,
                isRoot,
                isLeaf
        );
    }

    private static class AggregateAccumulator {

        private int nodeCount;
        private int transactionCount;
        private double totalAmount;
    }
}