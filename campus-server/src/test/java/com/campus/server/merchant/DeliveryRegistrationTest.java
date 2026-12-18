package com.campus.server.merchant;

import com.campus.common.protocol.MessageType;
import com.campus.server.ServerMain;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DeliveryRegistrationTest {
    @Test
    void allDMessagesAreRegistered() {
        var registry = ServerMain.buildRegistry();
        for (MessageType type : MessageType.values()) {
            if ("D".equals(type.owner())) {
                assertTrue(registry.isRegistered(type), type.name());
            }
        }
    }
}
