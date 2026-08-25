package com.example.optools.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
public class TargetRegistry {

    private final Map<String, DataSource> dataSources;
    private final Map<String, Boolean> availability = new ConcurrentHashMap<>();

    public TargetRegistry(TargetsProperties properties) {
        this.dataSources = properties.targets().entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> toDataSource(entry.getValue())));
    }

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);

    private static DataSource toDataSource(TargetsProperties.Target target) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(target.jdbcUrl());
        config.setUsername(target.username());
        config.setPassword(target.password());
        // 負值代表：不要在建構子裡等連線建立完成再回傳，連不上也不拋例外——
        // 這樣一顆 Target 連不上不會擋住整個應用程式啟動。真正的可用性判斷
        // 交給下面 probeConnectivity() 自己去試連線、自己吞例外。
        config.setInitializationFailTimeout(-1);
        // 連不上時要快速判定為不可用，不能用 driver 預設的長 timeout 卡住啟動流程。
        config.setConnectionTimeout(CONNECT_TIMEOUT.toMillis());
        return new HikariDataSource(config);
    }

    @PostConstruct
    void probeConnectivity() {
        dataSources.forEach((targetId, dataSource) -> {
            try (Connection connection = dataSource.getConnection()) {
                availability.put(targetId, true);
            } catch (SQLException | RuntimeException e) {
                // 連不上的原因五花八門：網路不通是 SQLException，但 URL 格式錯誤、
                // 找不到對應 driver 這類問題，Hikari 是丟 RuntimeException（例如
                // PoolInitializationException）。這裡的目的只是「判斷可不可用」，
                // 不管是哪種原因失敗，都不該讓應用程式啟動跟著炸掉。
                availability.put(targetId, false);
            }
        });
    }

    public boolean isAvailable(String targetId) {
        return availability.getOrDefault(targetId, false);
    }

    public Set<String> targetIds() {
        return dataSources.keySet();
    }

    public DataSource dataSource(String targetId) {
        DataSource dataSource = dataSources.get(targetId);
        if (dataSource == null) {
            throw new IllegalArgumentException("Unknown target: " + targetId);
        }
        return dataSource;
    }
}
