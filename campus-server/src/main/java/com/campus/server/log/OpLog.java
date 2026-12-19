package com.campus.server.log;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 操作日志（负责人 B，任务 B06）。每条一行，追加到 logs/operation.log：
 * <pre>2026-12-17 20:15:03 | student01 | LOGIN | 登录成功</pre>
 * 其他成员在关键操作成功后调用：OpLog.record(session.user().username(), "CLAIM_ORDER", "订单 7")
 */
public final class OpLog {
    /** 日志文件位置。测试时可以改成临时文件。 */
    public static Path file = Path.of("logs", "operation.log");

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** synchronized：多个线程同时写时排队，相当于 C++ 里加了一把互斥锁。 */
    public static synchronized void record(String username, String action, String detail) {
        String line = LocalDateTime.now().format(TIME) + " | " + username + " | " + action + " | " + detail;
        line = line.replace('\r', ' ').replace('\n', ' ') + System.lineSeparator();
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            // 类似 Python 的 open(file, "a", encoding="utf-8").write(line)
            Files.writeString(file, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            // 写日志失败不应该让业务失败，打印一下就行
            System.err.println("写操作日志失败：" + e.getMessage());
        }
    }
}
