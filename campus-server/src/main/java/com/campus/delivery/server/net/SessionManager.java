package com.campus.delivery.server.net;

import com.campus.delivery.common.protocol.PushMessage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 在线会话管理。推送广播只发给已登录会话。
 */
public class SessionManager {

    private final ConcurrentMap<String, ClientSession> sessions = new ConcurrentHashMap<>();

    public void add(ClientSession session) {
        sessions.put(session.getId(), session);
    }

    public void remove(ClientSession session) {
        sessions.remove(session.getId());
    }

    public Collection<ClientSession> all() {
        return new ArrayList<>(sessions.values());
    }

    public void broadcast(PushMessage pushMessage) {
        for (ClientSession session : sessions.values()) {
            if (session.getProfile() != null) {
                session.send(pushMessage);
            }
        }
    }

    public void closeAll() {
        for (ClientSession session : sessions.values()) {
            session.close();
        }
        sessions.clear();
    }

    public int onlineCount() {
        return sessions.size();
    }
}
