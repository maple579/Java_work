package com.campus.server.log;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 每次操作向 logs/operation.log 追加一行。 */
public final class OpLog {
    private static final Path FILE = Path.of("logs", "operation.log");

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** synchronized：多个线程同时写时排队，相当于 C++ 里加了一把互斥锁。 */
    public static synchronized void record(String username, String action, String detail) {
        String line = LocalDateTime.now().format(TIME) + " | " + username + " | " + action + " | " + detail;
        line = line.replace('\r', ' ').replace('\n', ' ') + System.lineSeparator();
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            // 写日志失败不应该让业务失败，打印一下就行
            System.err.println("写操作日志失败：" + e.getMessage());
        }
    }
}
