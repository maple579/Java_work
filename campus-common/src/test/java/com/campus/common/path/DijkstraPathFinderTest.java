package com.campus.common.path;

import com.campus.common.dto.MapData;
import com.campus.common.model.MapEdge;
import com.campus.common.model.MapNode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DijkstraPathFinderTest {
    private final PathFinder finder = PathFinders.create(new MapData(
            List.of(new MapNode(2, "荔园食堂", 279, 284), new MapNode(3, "图书馆", 318, 497),
                    new MapNode(4, "教学楼", 204, 398), new MapNode(10, "软件工程学院", 430, 361),
                    new MapNode(11, "南门", 524, 588), new MapNode(12, "华厦门", 105, 83)),
            List.of(new MapEdge(2, 4, 330), new MapEdge(3, 4, 320), new MapEdge(3, 11, 550),
                    new MapEdge(2, 10, 410), new MapEdge(10, 11, 650))));

    @Test
    void sameNode() {
        assertEquals(new PathResult(true, List.of(12), 0), finder.shortestPath(12, 12));
    }

    @Test
    void unreachableOrMissing() {
        assertEquals(PathResult.unreachable(), finder.shortestPath(2, 12));
        assertEquals(PathResult.unreachable(), finder.shortestPath(99, 99));
    }

    @Test
    void shorterRouteInBothDirections() {
        // 经过软件工程学院 1060 米，经过教学楼和图书馆 1200 米。
        assertEquals(new PathResult(true, List.of(2, 10, 11), 1060), finder.shortestPath(2, 11));
        assertEquals(new PathResult(true, List.of(11, 10, 2), 1060), finder.shortestPath(11, 2));
    }
}
