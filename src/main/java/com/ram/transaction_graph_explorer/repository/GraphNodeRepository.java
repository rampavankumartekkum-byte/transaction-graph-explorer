package com.ram.transaction_graph_explorer.repository;


import com.ram.transaction_graph_explorer.model.GraphNode;
import com.ram.transaction_graph_explorer.model.NodeDataset;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class GraphNodeRepository {

    private final ObjectMapper objectMapper;

    private final Map<String, GraphNode> nodeById = new HashMap<>();

    private final Map<String, List<GraphNode>> childrenByParentId = new HashMap<>();

    public GraphNodeRepository(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void loadData() throws IOException {

        ClassPathResource resource =
                new ClassPathResource("transactions-graph-nodes.json");

        try (InputStream inputStream = resource.getInputStream()) {

            NodeDataset dataset =
                    objectMapper.readValue(inputStream, NodeDataset.class);

            for (GraphNode node : dataset.getNodes()) {

                if (node.getTransactions() == null) {
                    node.setTransactions(new ArrayList<>());
                }

                nodeById.put(node.getId(), node);
            }

            for (GraphNode node : dataset.getNodes()) {

                String parentId = node.getParentId();

                if (parentId != null) {
                    childrenByParentId
                            .computeIfAbsent(parentId, key -> new ArrayList<>())
                            .add(node);
                }
            }
        }
    }

    public GraphNode findById(String id) {
        return nodeById.get(id);
    }

    public boolean exists(String id) {
        return nodeById.containsKey(id);
    }

    public List<GraphNode> findChildren(String parentId) {
        return Collections.unmodifiableList(
                childrenByParentId.getOrDefault(parentId, Collections.emptyList())
        );
    }

    public Map<String, GraphNode> getNodeById() {
        return Collections.unmodifiableMap(nodeById);
    }
}