package com.ram.transaction_graph_explorer.controller;

import com.ram.transaction_graph_explorer.dto.ChildTransactionResponse;
import com.ram.transaction_graph_explorer.dto.GraphNodeResponse;
import com.ram.transaction_graph_explorer.service.GraphNodeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/graph/nodes")
public class GraphNodeController {

    private final GraphNodeService graphNodeService;

    public GraphNodeController(GraphNodeService graphNodeService) {
        this.graphNodeService = graphNodeService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<GraphNodeResponse> getNode(
            @PathVariable String id,
            @RequestParam(required = false) Integer maxDepth) {

        return ResponseEntity.ok(
                graphNodeService.getNode(id, maxDepth)
        );
    }

    @GetMapping("/{id}/children-transactions")
    public ResponseEntity<List<ChildTransactionResponse>>
    getChildrenTransactions(
            @PathVariable String id,
            @RequestParam(required = false) Double minAmount,
            @RequestParam(required = false) Double maxAmount,
            @RequestParam(required = false) String txnType) {

        return ResponseEntity.ok(
                graphNodeService.getChildrenTransactions(
                        id,
                        minAmount,
                        maxAmount,
                        txnType
                )
        );
    }
}