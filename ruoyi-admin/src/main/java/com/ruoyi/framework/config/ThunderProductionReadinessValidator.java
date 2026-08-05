package com.ruoyi.framework.config;

import java.util.List;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import com.ruoyi.framework.config.properties.EnterpriseWebSecurityProperties;
import com.ruoyi.system.security.ThunderCredentialCrypto;

/** 生产 Profile 的安全配置启动门禁，防止服务携带空密钥或通配跨域规则上线。 */
@Component
@Profile("prod")
public class ThunderProductionReadinessValidator implements ApplicationRunner
{
    @Value("${token.secret:}") private String tokenSecret;
    @Value("${spring.datasource.druid.master.username:}") private String databaseUsername;
    @Value("${spring.datasource.druid.master.password:}") private String databasePassword;
    @Value("${spring.data.redis.password:}") private String redisPassword;
    @Value("${thunder.security.request-clock-skew-seconds:60}") private long clockSkewSeconds;
    @Value("${thunder.security.nonce-ttl-seconds:180}") private long nonceTtlSeconds;
    @Value("${thunder.security.rate-limit-per-minute:120}") private long rateLimitPerMinute;
    @Value("${thunder.ingest.max-payload-bytes:262144}") private int maxPayloadBytes;
    @Value("${thunder.governance.observation-retention-days:90}") private int observationRetentionDays;
    @Value("${thunder.governance.event-retention-days:180}") private int eventRetentionDays;
    @Value("${thunder.governance.alert-retention-days:365}") private int alertRetentionDays;
    @Value("${thunder.governance.batch-size:1000}") private int governanceBatchSize;
    @Value("${thunder.governance.confirmation-ttl-seconds:600}") private long confirmationTtlSeconds;
    @Value("${thunder.governance.lock-ttl-seconds:1800}") private long governanceLockTtlSeconds;
    @Value("${thunder.governance.scheduled-enabled:false}") private boolean governanceScheduledEnabled;
    @Value("${thunder.governance.cron:-}") private String governanceCron;
    @Value("${thunder.simulation.enabled:false}") private boolean simulationEnabled;
    @Autowired private ThunderCredentialCrypto credentialCrypto;
    @Autowired private EnterpriseWebSecurityProperties webSecurity;

    /**
     * 启动完成前验证只由部署环境提供的安全参数。
     * @throws IllegalStateException 任一生产安全前提不满足时阻止应用接受流量
     */
    @Override
    public void run(ApplicationArguments args)
    {
        if (tokenSecret == null || tokenSecret.getBytes(StandardCharsets.UTF_8).length < 64)
        {
            throw new IllegalStateException("生产环境 RUOYI_TOKEN_SECRET 必须至少包含 64 个 UTF-8 字节");
        }
        if (databaseUsername == null || databaseUsername.isBlank()
                || databasePassword == null || databasePassword.isBlank())
        {
            throw new IllegalStateException("生产环境数据库用户名和密码不能为空");
        }
        if (redisPassword == null || redisPassword.isBlank())
        {
            throw new IllegalStateException("生产环境 REDIS_PASSWORD 不能为空");
        }
        credentialCrypto.validateConfiguration();
        if (clockSkewSeconds < 1 || clockSkewSeconds > 300
                || nonceTtlSeconds < clockSkewSeconds * 2 || nonceTtlSeconds > 3600)
        {
            throw new IllegalStateException("设备时钟窗口必须为1-300秒，Nonce TTL至少为其两倍且不超过3600秒");
        }
        if (rateLimitPerMinute < 1 || rateLimitPerMinute > 10000
                || maxPayloadBytes < 1024 || maxPayloadBytes > 1_048_576)
        {
            throw new IllegalStateException("设备限流或最大报文大小超出生产安全范围");
        }
        if (observationRetentionDays < 1 || eventRetentionDays < 1 || alertRetentionDays < 1
                || observationRetentionDays > 3650 || eventRetentionDays > 3650 || alertRetentionDays > 3650
                || governanceBatchSize < 100 || governanceBatchSize > 10000)
        {
            throw new IllegalStateException("数据治理保留天数必须为1-3650，批大小必须为100-10000");
        }
        if (confirmationTtlSeconds < 60 || confirmationTtlSeconds > 3600
                || governanceLockTtlSeconds < 60 || governanceLockTtlSeconds > 7200)
        {
            throw new IllegalStateException("数据治理确认令牌或分布式锁 TTL 超出生产安全范围");
        }
        if (governanceScheduledEnabled && (governanceCron == null || governanceCron.isBlank()
                || "-".equals(governanceCron)))
        {
            throw new IllegalStateException("启用定时数据治理时必须显式配置有效 cron");
        }
        List<String> origins = webSecurity.getCorsAllowedOriginPatterns();
        if (origins == null || origins.isEmpty() || origins.stream().anyMatch(this::isWildcardOrigin))
        {
            throw new IllegalStateException("生产环境 CORS_ALLOWED_ORIGINS 必须配置明确来源，禁止通配符");
        }
        if (webSecurity.isExposeSwagger() || webSecurity.isExposeDruid())
        {
            throw new IllegalStateException("生产环境不得公开 Swagger 或 Druid 管理控制台");
        }
        if (simulationEnabled)
        {
            throw new IllegalStateException("生产环境禁止启用雷暴模拟数据源");
        }
    }

    private boolean isWildcardOrigin(String origin)
    {
        return origin == null || origin.isBlank() || origin.contains("*");
    }
}
