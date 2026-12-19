package com.campus.server.log;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** B06 操作日志。 */
class OpLogTest {

    @Test
    void appendsOneLinePerRecord(@TempDir Path dir) throws Exception {
        Path original = OpLog.file;
        OpLog.file = dir.resolve("operation.log");  // 写到临时文件，测试结束自动删除
        try {
            OpLog.record("student01\r\n", "LOGIN", "登录成功");
            OpLog.record("rider01", "CLAIM_ORDER", "订单 7\n抢单成功");

            List<String> lines = Files.readAllLines(OpLog.file);
            assertEquals(2, lines.size());
            assertTrue(lines.get(0).endsWith(" | student01   | LOGIN | 登录成功"));
            assertTrue(lines.get(1).endsWith(" | rider01 | CLAIM_ORDER | 订单 7 抢单成功"));
        } finally {
            OpLog.file = original;
        }
    }
}
