package com.ruoyi.system.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 数据治理执行请求，只接受预览接口签发的一次性确认令牌。
 */
public class ThunderGovernanceCleanRequest
{
    @NotBlank(message = "确认令牌不能为空")
    @Pattern(regexp = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$",
            message = "确认令牌格式不正确")
    private String confirmationToken;

    public String getConfirmationToken()
    {
        return confirmationToken;
    }

    public void setConfirmationToken(String confirmationToken)
    {
        this.confirmationToken = confirmationToken;
    }
}
