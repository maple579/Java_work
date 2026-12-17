package com.campus.server;

import com.campus.server.admin.AdminModule;
import com.campus.server.auth.AuthModule;
import com.campus.server.core.HandlerModule;
import com.campus.server.core.HandlerRegistry;
import com.campus.server.map.MapModule;
import com.campus.server.merchant.MerchantModule;
import com.campus.server.net.SocketServer;
import com.campus.server.rider.RiderModule;
import com.campus.server.student.StudentModule;

import java.util.List;

/** 服务端入口（负责人 A）。 */
public final class ServerMain {
    public static final int PORT = 18888;

    private ServerMain() {
    }

    /** 创建并注册所有业务模块。测试里也可以调用它拿到完整的分发器。 */
    public static HandlerRegistry buildRegistry() {
        HandlerRegistry registry = new HandlerRegistry();
        List<HandlerModule> modules = List.of(
                new AuthModule(),      // B
                new AdminModule(),     // B
                new MapModule(),       // A
                new StudentModule(),   // C
                new MerchantModule(),  // D
                new RiderModule());    // D
        modules.forEach(m -> m.register(registry));
        return registry;
    }

    public static void main(String[] args) throws Exception {
        new SocketServer(PORT, buildRegistry()).start();
    }
}
