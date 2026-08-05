package com.ruoyi.system.service.governance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.mapper.ThunderAlertMapper;
import com.ruoyi.system.mapper.ThunderGovernanceRunMapper;
import com.ruoyi.system.mapper.ThunderLightningEventMapper;
import com.ruoyi.system.mapper.ThunderObservationMapper;

/** 验证每批删除必须伴随同一运行审计计数更新，否则批处理函数失败。 */
class ThunderGovernanceBatchExecutorTest
{
    private ThunderGovernanceBatchExecutor executor;
    private ThunderObservationMapper observationMapper;
    private ThunderGovernanceRunMapper runMapper;

    @BeforeEach
    void setUp()
    {
        executor = new ThunderGovernanceBatchExecutor();
        observationMapper = org.mockito.Mockito.mock(ThunderObservationMapper.class);
        runMapper = org.mockito.Mockito.mock(ThunderGovernanceRunMapper.class);
        ReflectionTestUtils.setField(executor, "observationMapper", observationMapper);
        ReflectionTestUtils.setField(executor, "eventMapper",
                org.mockito.Mockito.mock(ThunderLightningEventMapper.class));
        ReflectionTestUtils.setField(executor, "alertMapper", org.mockito.Mockito.mock(ThunderAlertMapper.class));
        ReflectionTestUtils.setField(executor, "runMapper", runMapper);
    }

    @Test
    void recordsDeletedRowsInSameBatchCall()
    {
        when(observationMapper.deleteGovernanceBatch("2026-01-01 00:00:00", 99L, 1000)).thenReturn(200);
        when(runMapper.incrementObservationDeleted(7L, 200)).thenReturn(1);

        assertEquals(200, executor.deleteObservationBatch(7L, "2026-01-01 00:00:00", 99L, 1000));
        verify(runMapper).incrementObservationDeleted(7L, 200);
    }

    @Test
    void rejectsBatchWhenAuditRowCannotBeUpdated()
    {
        when(observationMapper.deleteGovernanceBatch("2026-01-01 00:00:00", 99L, 1000)).thenReturn(200);
        when(runMapper.incrementObservationDeleted(7L, 200)).thenReturn(0);

        assertThrows(ServiceException.class,
                () -> executor.deleteObservationBatch(7L, "2026-01-01 00:00:00", 99L, 1000));
    }
}
