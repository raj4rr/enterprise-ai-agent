package com.example.agent;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@SpringBootTest(properties = {
    "spring.sql.init.mode=never",
    "spring.ai.chat.memory.repository.jdbc.initialize-schema=never",
    "spring.ai.openai.api-key=dummy-key-for-test",
    "management.health.db.enabled=false",
    "management.health.redis.enabled=false"
})
class AgentApplicationTests {

    private static Object defaultFor(Class<?> type) {
        if (type.equals(boolean.class)) return false;
        if (type.equals(int.class)) return 0;
        if (type.equals(long.class)) return 0L;
        if (type.equals(double.class)) return 0.0;
        if (type.equals(float.class)) return 0.0f;
        if (type.equals(short.class)) return (short) 0;
        if (type.equals(byte.class)) return (byte) 0;
        if (type.equals(char.class)) return '\0';
        return null;
    }

    @TestConfiguration
    static class TestConfig {
        @Bean
        @Primary
        DataSource dataSource() {
            DatabaseMetaData dummyMeta = (DatabaseMetaData) Proxy.newProxyInstance(
                DatabaseMetaData.class.getClassLoader(),
                new Class<?>[]{DatabaseMetaData.class},
                (p, m, a) -> {
                    if ("getDatabaseProductName".equals(m.getName())) return "PostgreSQL";
                    if ("getDatabaseProductVersion".equals(m.getName())) return "16";
                    if ("getDriverName".equals(m.getName())) return "PostgreSQL JDBC Driver";
                    if ("getDriverVersion".equals(m.getName())) return "42.7.8";
                    if ("getDatabaseMajorVersion".equals(m.getName())) return 16;
                    if ("getDatabaseMinorVersion".equals(m.getName())) return 0;
                    if ("getJDBCMajorVersion".equals(m.getName())) return 4;
                    if ("getJDBCMinorVersion".equals(m.getName())) return 2;
                    return defaultFor(m.getReturnType());
                }
            );

            Connection dummyConn = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if ("getMetaData".equals(method.getName())) return dummyMeta;
                    if ("isClosed".equals(method.getName())) return false;
                    if ("close".equals(method.getName())) return null;
                    if ("toString".equals(method.getName())) return "DummyConnection";
                    return defaultFor(method.getReturnType());
                }
            );

            return (DataSource) Proxy.newProxyInstance(
                DataSource.class.getClassLoader(),
                new Class<?>[]{DataSource.class},
                (proxy, method, args) -> {
                    if ("getConnection".equals(method.getName())) return dummyConn;
                    if ("isWrapperFor".equals(method.getName())) return false;
                    if ("toString".equals(method.getName())) return "DummyDataSource";
                    return defaultFor(method.getReturnType());
                }
            );
        }
    }

    @Test
    void contextLoads() {
    }
}


