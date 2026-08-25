package com.ram.transaction_graph_explorer.service;

import com.ram.transaction_graph_explorer.dto.GraphNodeResponse;
import com.ram.transaction_graph_explorer.dto.NodeSummaryResponse;
import com.ram.transaction_graph_explorer.exception.CycleDetectedException;
import com.ram.transaction_graph_explorer.exception.GraphNodeNotFoundException;
import com.ram.transaction_graph_explorer.exception.InvalidDepthException;
import com.ram.transaction_graph_explorer.model.GraphNode;
import com.ram.transaction_graph_explorer.model.NodeTransaction;
import com.ram.transaction_graph_explorer.repository.GraphNodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GraphNodeServiceTest {

    private GraphNodeRepository repository;
    private GraphNodeService service;

    @BeforeEach
    void setUp() {

        repository = Mockito.mock(GraphNodeRepository.class);

        GraphNode n1 = node(
                "N1",
                null,
                "Node 1"
        );

        GraphNode n2 = node(
                "N2",
                "N1",
                "Node 2"
        );

        GraphNode n3 = node(
                "N3",
                "N1",
                "Node 3"
        );

        GraphNode n4 = node(
                "N4",
                "N2",
                "Node 4"
        );

        Mockito.when(repository.findById(Mockito.anyString()))
                .thenAnswer(invocation ->
                        Map.of(
                                "N1", n1,
                                "N2", n2,
                                "N3", n3,
                                "N4", n4
                        ).get(invocation.getArgument(0))
                );

        Mockito.when(repository.exists(Mockito.anyString()))
                .thenAnswer(invocation ->
                        Map.of(
                                "N1", n1,
                                "N2", n2,
                                "N3", n3,
                                "N4", n4
                        ).containsKey(invocation.getArgument(0))
                );

        Mockito.when(repository.findChildren("N1"))
                .thenReturn(List.of(n2, n3));

        Mockito.when(repository.findChildren("N2"))
                .thenReturn(List.of(n4));

        Mockito.when(repository.findChildren("N3"))
                .thenReturn(List.of());

        Mockito.when(repository.findChildren("N4"))
                .thenReturn(List.of());

        service = new GraphNodeService(repository);
    }

    @Test
    void shouldCalculateRootLevel() {

        GraphNodeResponse response =
                service.getNode("N1", null);

        assertEquals(0, response.node().level());
        assertTrue(response.node().isRoot());
        assertFalse(response.node().isLeaf());
    }

    @Test
    void shouldCalculateChildLevel() {

        GraphNodeResponse response =
                service.getNode("N2", null);

        assertEquals(1, response.node().level());
        assertFalse(response.node().isRoot());
    }

    @Test
    void shouldBuildParentChain() {

        GraphNodeResponse response =
                service.getNode("N4", null);

        assertEquals(
                List.of("N1", "N2"),
                response.parentChain()
                        .stream()
                        .map(NodeSummaryResponse::id)
                        .toList()
        );
    }

    @Test
    void shouldReturnOnlyDirectChildren() {

        GraphNodeResponse response =
                service.getNode("N1", null);

        assertEquals(
                List.of("N2", "N3"),
                response.children()
                        .stream()
                        .map(NodeSummaryResponse::id)
                        .toList()
        );
    }

    @Test
    void shouldDetectLeaf() {

        GraphNodeResponse response =
                service.getNode("N4", null);

        assertTrue(response.node().isLeaf());
    }

    @Test
    void shouldRejectMissingNode() {

        assertThrows(
                GraphNodeNotFoundException.class,
                () -> service.getNode("N999", null)
        );
    }

    @Test
    void shouldRejectInvalidDepth() {

        assertThrows(
                InvalidDepthException.class,
                () -> service.getNode("N1", -1)
        );

        assertThrows(
                InvalidDepthException.class,
                () -> service.getNode("N1", 11)
        );
    }

    @Test
    void shouldReturnNestedChildrenForDepthGreaterThanOne() {

        GraphNodeResponse response =
                service.getNode("N1", 2);

        assertEquals(2, response.childrenTree().size());

        assertEquals(
                "N4",
                response.childrenTree()
                        .get(0)
                        .children()
                        .get(0)
                        .node()
                        .id()
        );
    }

    @Test
    void shouldDetectCycle() {

        GraphNode n1 = node("N1", "N2", "Node 1");
        GraphNode n2 = node("N2", "N1", "Node 2");

        Mockito.when(repository.findById("N1")).thenReturn(n1);
        Mockito.when(repository.findById("N2")).thenReturn(n2);

        Mockito.when(repository.exists("N1")).thenReturn(true);
        Mockito.when(repository.exists("N2")).thenReturn(true);

        Mockito.when(repository.findChildren("N1"))
                .thenReturn(List.of(n2));

        Mockito.when(repository.findChildren("N2"))
                .thenReturn(List.of(n1));

        assertThrows(
                CycleDetectedException.class,
                () -> service.getNode("N1", null)
        );
    }

    private GraphNode node(
            String id,
            String parentId,
            String name) {

        NodeTransaction transaction =
                new NodeTransaction();

        transaction.setTxnId(id + "-TXN");
        transaction.setDirection("CREDIT");
        transaction.setTxnType("TRANSFER");
        transaction.setAmount(100);
        transaction.setCurrency("INR");
        transaction.setTimestamp(
                "2025-01-01T10:00:00Z"
        );
        transaction.setDescription("Test transaction");

        return new GraphNode(
                id,
                parentId,
                name,
                "ACC-" + id,
                List.of(transaction)
        );
    }
}