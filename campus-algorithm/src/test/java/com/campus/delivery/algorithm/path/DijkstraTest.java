package com.campus.delivery.algorithm.path;

import com.campus.delivery.algorithm.graph.Graph;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DijkstraTest {

    private Graph sampleGraph() {
        Graph graph = new Graph();
        graph.addUndirectedEdge(1, 2, 4);
        graph.addUndirectedEdge(2, 3, 3);
        graph.addUndirectedEdge(1, 3, 10);
        graph.addUndirectedEdge(3, 4, 2);
        graph.addUndirectedEdge(2, 4, 20);
        graph.addNode(9);
        return graph;
    }

    @Test
    void sameNodeReturnsZeroDistance() {
        Graph graph = sampleGraph();
        PathResult result = Dijkstra.shortestPath(graph, 2, 2);
        assertTrue(result.isReachable());
        assertEquals(0.0, result.getDistance());
        assertEquals(List.of(2L), result.getNodes());
    }

    @Test
    void findsShortestPath() {
        PathResult result = Dijkstra.shortestPath(sampleGraph(), 1, 4);
        assertTrue(result.isReachable());
        assertEquals(9.0, result.getDistance());
        assertEquals(List.of(1L, 2L, 3L, 4L), result.getNodes());
    }

    @Test
    void disconnectedNodeIsUnreachable() {
        PathResult result = Dijkstra.shortestPath(sampleGraph(), 1, 9);
        assertFalse(result.isReachable());
        assertEquals(0, result.getNodes().size());
    }

    @Test
    void unknownNodeIsUnreachable() {
        assertFalse(Dijkstra.shortestPath(sampleGraph(), 1, 999).isReachable());
        assertFalse(Dijkstra.shortestPath(sampleGraph(), 999, 1).isReachable());
    }

    @Test
    void negativeEdgeIsRejected() {
        Graph graph = new Graph();
        assertThrows(IllegalArgumentException.class, () -> graph.addEdge(1, 2, -1));
    }
}
