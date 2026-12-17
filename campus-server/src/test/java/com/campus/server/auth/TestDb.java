package com.campus.server.auth;

import com.campus.server.db.Db;
import org.junit.jupiter.api.Assumptions;

/** 需要数据库的测试先调用 require()：连不上数据库时跳过测试，而不是报失败。 */
public final class TestDb {

    public static void require() {
        boolean ok;
        try (var conn = Db.open()) {
            ok = true;
        } catch (Exception e) {
            ok = false;
        }
        Assumptions.assumeTrue(ok, "跳过：连不上 campus_delivery 数据库");
    }
}
