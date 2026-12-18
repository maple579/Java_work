package com.campus.delivery.common.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 路径计算结果：节点序列与总距离。
 */
public class RouteResult {

    public boolean reachable;
    public double distanceMeters;
    public List<Long> nodeIds = new ArrayList<>();
    public String message;

    public static RouteResult reachable(List<Long> nodeIds, double distanceMeters) {
        RouteResult result = new RouteResult();
        result.reachable = true;
        result.nodeIds = nodeIds == null ? new ArrayList<>() : new ArrayList<>(nodeIds);
        result.distanceMeters = distanceMeters;
        result.message = "最短路径";
        return result;
    }

    public static RouteResult unreachable(String message) {
        RouteResult result = new RouteResult();
        result.reachable = false;
        result.message = message;
        return result;
    }
}
