package com.campus.common.path;

import com.campus.common.dto.MapData;

/** 所有人通过这里获取 PathFinder，不要直接 new 具体实现。 */
public final class PathFinders {
    private PathFinders() {
    }

    public static PathFinder create(MapData map) {
        return new DijkstraPathFinder(map);
    }
}
