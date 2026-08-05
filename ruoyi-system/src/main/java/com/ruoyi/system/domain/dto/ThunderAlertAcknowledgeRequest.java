package com.ruoyi.system.domain.dto;

import java.io.Serializable;
import jakarta.validation.constraints.Size;

/** 人工确认告警的受控输入。 */
public class ThunderAlertAcknowledgeRequest implements Serializable
{
    private static final long serialVersionUID = 1L;
    @Size(max = 500)
    private String handleRemark;

    public String getHandleRemark() { return handleRemark; }
    public void setHandleRemark(String handleRemark) { this.handleRemark = handleRemark; }
}
