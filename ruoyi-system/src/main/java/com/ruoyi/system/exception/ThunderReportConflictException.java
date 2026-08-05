package com.ruoyi.system.exception;

/** 设备 messageId、sequence 或幂等台账状态与当前报文冲突。 */
public class ThunderReportConflictException extends RuntimeException
{
    private static final long serialVersionUID = 1L;

    public ThunderReportConflictException(String message)
    {
        super(message);
    }
}
