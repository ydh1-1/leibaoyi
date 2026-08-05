package com.ruoyi.system.domain;

/**
 * 单张治理表的只读边界：预览行数以及当时可见的最大主键。
 * 最大主键用于冻结清理范围，避免预览后迟到的数据被意外纳入同一次执行。
 */
public class ThunderGovernanceBoundary
{
    private long rowCount;
    private Long maxId;

    public long getRowCount()
    {
        return rowCount;
    }

    public void setRowCount(long rowCount)
    {
        this.rowCount = rowCount;
    }

    public Long getMaxId()
    {
        return maxId;
    }

    public void setMaxId(Long maxId)
    {
        this.maxId = maxId;
    }
}
