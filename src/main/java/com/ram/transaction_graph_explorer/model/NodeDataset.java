package com.ram.transaction_graph_explorer.model;

import java.util.ArrayList;
import java.util.List;

public class NodeDataset {

    private List<GraphNode> nodes = new ArrayList<>();

    public List<GraphNode> getNodes() {
        return nodes;
    }

    public void setNodes(List<GraphNode> nodes) {
        this.nodes = nodes;
    }
}
