package com.campus.server;

import com.campus.server.auth.AuthModule;
import com.campus.server.core.HandlerRegistry;
import com.campus.server.map.MapModule;
import com.campus.server.merchant.MerchantModule;
import com.campus.server.net.SocketServer;
import com.campus.server.rider.RiderModule;
import com.campus.server.student.StudentModule;

/** 服务端入口。 */
public final class ServerMain {
    public static final int PORT = 18888;

    private ServerMain() {
    }

    public static void main(String[] args) throws Exception {
        HandlerRegistry registry = new HandlerRegistry();
        new AuthModule().register(registry);
        new MapModule().register(registry);
        new StudentModule().register(registry);
        new MerchantModule().register(registry);
        new RiderModule().register(registry);
        new SocketServer(PORT, registry).start();
    }
}
