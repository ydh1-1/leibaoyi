package com.ruoyi.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.ThunderGovernanceBoundary;
import com.ruoyi.system.domain.ThunderGovernancePlan;
import com.ruoyi.system.domain.ThunderGovernanceRun;
import com.ruoyi.system.domain.dto.ThunderGovernanceCleanRequest;
import com.ruoyi.system.mapper.ThunderAlertMapper;
import com.ruoyi.system.mapper.ThunderLightningEventMapper;
import com.ruoyi.system.mapper.ThunderObservationMapper;
import com.ruoyi.system.service.governance.ThunderGovernanceAuditService;
import com.ruoyi.system.service.governance.ThunderGovernanceBatchExecutor;
import com.ruoyi.system.service.governance.ThunderGovernanceConfirmationStore;
import com.ruoyi.system.service.governance.ThunderGovernanceLock;

/** 验证治理预览冻结、分批执行、持续审计和失败释放锁的核心安全契约。 */
class ThunderDataGovernanceServiceImplTest
{
    private ThunderDataGovernanceServiceImpl service;
    private ThunderObservationMapper observationMapper;
    private ThunderLightningEventMapper eventMapper;
    private ThunderAlertMapper alertMapper;
    private ThunderGovernanceConfirmationStore confirmationStore;
    private ThunderGovernanceLock governanceLock;
    private ThunderGovernanceBatchExecutor batchExecutor;
    private ThunderGovernanceAuditService auditService;

    @BeforeEach
    void setUp()
    {
        service = new ThunderDataGovernanceServiceImpl();
        observationMapper = org.mockito.Mockito.mock(ThunderObservationMapper.class);
        eventMapper = org.mockito.Mockito.mock(ThunderLightningEventMapper.class);
        alertMapper = org.mockito.Mockito.mock(ThunderAlertMapper.class);
        confirmationStore = org.mockito.Mockito.mock(ThunderGovernanceConfirmationStore.class);
        governanceLock = org.mockito.Mockito.mock(ThunderGovernanceLock.class);
        batchExecutor = org.mockito.Mockito.mock(ThunderGovernanceBatchExecutor.class);
        auditService = org.mockito.Mockito.mock(ThunderGovernanceAuditService.class);
        ReflectionTestUtils.setField(service, "observationMapper", observationMapper);
        ReflectionTestUtils.setField(service, "eventMapper", eventMapper);
        ReflectionTestUtils.setField(service, "alertMapper", alertMapper);
        ReflectionTestUtils.setField(service, "confirmationStore", confirmationStore);
        ReflectionTestUtils.setField(service, "governanceLock", governanceLock);
        ReflectionTestUtils.setField(service, "batchExecutor", batchExecutor);
        ReflectionTestUtils.setField(service, "auditService", auditService);
        ReflectionTestUtils.setField(service, "observationRetentionDays", 90);
        ReflectionTestUtils.setField(service, "eventRetentionDays", 180);
        ReflectionTestUtils.setField(service, "alertRetentionDays", 365);
        ReflectionTestUtils.setField(service, "batchSize", 1000);
        org.mockito.Mockito.doAnswer(invocation ->
        {
            ((ThunderGovernanceRun) invocation.getArgument(0)).setRunId(1L);
            return null;
        }).when(auditService).start(any(ThunderGovernanceRun.class));
    }

    @Test
    void previewBindsFrozenPlanToCurrentOperator()
    {
        when(observationMapper.selectGovernanceBoundary(any())).thenReturn(boundary(12, 120L));
        when(eventMapper.selectGovernanceBoundary(any())).thenReturn(boundary(3, 30L));
        when(alertMapper.selectGovernanceBoundary(any())).thenReturn(boundary(1, 10L));
        when(confirmationStore.issue(any())).thenReturn("11111111-1111-1111-1111-111111111111");
        when(confirmationStore.getConfirmationTtlSeconds()).thenReturn(600L);

        assertEquals("11111111-1111-1111-1111-111111111111",
                service.preview(9L).get("confirmationToken"));
        ArgumentCaptor<ThunderGovernancePlan> planCaptor = ArgumentCaptor.forClass(ThunderGovernancePlan.class);
        verify(confirmationStore).issue(planCaptor.capture());
        assertEquals(9L, planCaptor.getValue().getOperatorUserId());
        assertEquals(120L, planCaptor.getValue().getObservation().getMaxId());
    }

    @Test
    void cleanCommitsSmallBatchesAndAuditsEachCommittedProgress()
    {
        ThunderGovernancePlan plan = plan(boundary(1500, 2000L), boundary(0, null), boundary(0, null));
        when(governanceLock.acquire(any())).thenReturn(true);
        when(confirmationStore.consume("token", 9L)).thenReturn(plan);
        when(batchExecutor.deleteObservationBatch(any(),
                org.mockito.ArgumentMatchers.eq(plan.getObservationBefore()),
                org.mockito.ArgumentMatchers.eq(2000L), org.mockito.ArgumentMatchers.eq(1000)))
                .thenReturn(1000, 500);

        Object deleted = service.clean(request("token"), 9L).get("observationDeleted");

        assertEquals(1500L, deleted);
        verify(batchExecutor, times(2)).deleteObservationBatch(any(),
                org.mockito.ArgumentMatchers.eq(plan.getObservationBefore()),
                org.mockito.ArgumentMatchers.eq(2000L), org.mockito.ArgumentMatchers.eq(1000));
        verify(batchExecutor, never()).deleteEventBatch(any(), any(), any(),
                org.mockito.ArgumentMatchers.anyInt());
        verify(auditService).succeed(any(ThunderGovernanceRun.class));
        verify(governanceLock).release(any());
    }

    @Test
    void cleanRecordsFailureAndAlwaysReleasesLock()
    {
        ThunderGovernancePlan plan = plan(boundary(1, 5L), boundary(0, null), boundary(0, null));
        when(governanceLock.acquire(any())).thenReturn(true);
        when(confirmationStore.consume("token", 9L)).thenReturn(plan);
        when(batchExecutor.deleteObservationBatch(any(), any(), any(),
                org.mockito.ArgumentMatchers.anyInt()))
                .thenThrow(new IllegalStateException("database unavailable"));

        assertThrows(ServiceException.class, () -> service.clean(request("token"), 9L));

        verify(auditService).fail(any(ThunderGovernanceRun.class));
        verify(auditService, never()).succeed(any(ThunderGovernanceRun.class));
        verify(governanceLock).release(any());
    }

    private static ThunderGovernanceCleanRequest request(String token)
    {
        ThunderGovernanceCleanRequest request = new ThunderGovernanceCleanRequest();
        request.setConfirmationToken(token);
        return request;
    }

    private static ThunderGovernancePlan plan(ThunderGovernanceBoundary observation,
            ThunderGovernanceBoundary event, ThunderGovernanceBoundary alert)
    {
        ThunderGovernancePlan plan = new ThunderGovernancePlan();
        plan.setOperatorUserId(9L);
        plan.setObservationBefore("2026-01-01 00:00:00");
        plan.setEventBefore("2026-01-01 00:00:00");
        plan.setAlertBefore("2026-01-01 00:00:00");
        plan.setObservation(observation);
        plan.setEvent(event);
        plan.setClearedAlert(alert);
        return plan;
    }

    private static ThunderGovernanceBoundary boundary(long rows, Long maxId)
    {
        ThunderGovernanceBoundary boundary = new ThunderGovernanceBoundary();
        boundary.setRowCount(rows);
        boundary.setMaxId(maxId);
        return boundary;
    }
}
