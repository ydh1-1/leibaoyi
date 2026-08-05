package com.ruoyi.framework.config.properties;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Web 安全边界配置。
 * <p>生产默认不公开 Swagger/Druid，并仅允许明确配置的跨域来源；开发环境可通过 Profile 放开。</p>
 */
@Component
@ConfigurationProperties(prefix = "security.web")
public class EnterpriseWebSecurityProperties
{
    private boolean exposeSwagger = false;
    private boolean exposeDruid = false;
    private List<String> corsAllowedOriginPatterns = new ArrayList<>(List.of(
            "http://localhost:*", "http://127.0.0.1:*"));

    public boolean isExposeSwagger() { return exposeSwagger; }
    public void setExposeSwagger(boolean exposeSwagger) { this.exposeSwagger = exposeSwagger; }
    public boolean isExposeDruid() { return exposeDruid; }
    public void setExposeDruid(boolean exposeDruid) { this.exposeDruid = exposeDruid; }
    public List<String> getCorsAllowedOriginPatterns() { return corsAllowedOriginPatterns; }
    public void setCorsAllowedOriginPatterns(List<String> corsAllowedOriginPatterns)
    {
        this.corsAllowedOriginPatterns = corsAllowedOriginPatterns;
    }
}
