package com.campus.server.map;

import com.campus.common.dto.MapData;
import com.campus.common.model.Role;
import com.campus.common.path.PathFinders;
import com.campus.common.protocol.Json;
import com.campus.common.protocol.Message;
import com.campus.common.protocol.MessageType;
import com.campus.common.protocol.ResultCode;
import com.campus.server.core.HandlerRegistry;
import com.campus.server.core.Session;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 只读集成测试。准备好演示库后，在 IDEA 运行此类，配置 CAMPUS_DB_PASSWORD。 */
class MapModuleIT {
    @Test
    void readDemoMap() {
        HandlerRegistry registry = new HandlerRegistry();
        new MapModule().register(registry);
        Session student = Session.loggedIn(1, "student01", Role.STUDENT);
        Message response = registry.dispatch(student, Message.request("m1", MessageType.GET_MAP, null));
        assertEquals(ResultCode.OK, response.code(), response.message());
        MapData map = Json.fromTree(response.data(), MapData.class);
        assertEquals(12, map.nodes().size());
        assertEquals(16, map.edges().size());
        var finder = PathFinders.create(map);
        assertEquals(1060, finder.shortestPath(2, 11).distance());
        assertEquals(1510, finder.shortestPath(6, 3).distance());
        assertEquals(-1, finder.shortestPath(2, 12).distance());
    }
}
