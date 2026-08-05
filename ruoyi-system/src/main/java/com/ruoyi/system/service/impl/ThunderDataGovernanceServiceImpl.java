package com.ruoyi.system.service.impl;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.UUID;
import java.util.function.LongConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.ThunderGovernanceBoundary;
import com.ruoyi.system.domain.ThunderGovernancePlan;
import com.ruoyi.system.domain.ThunderGovernanceRun;
import com.ruoyi.system.domain.dto.ThunderGovernanceCleanRequest;
import com.ruoyi.system.mapper.ThunderAlertMapper;
import com.ruoyi.system.mapper.ThunderLightningEventMapper;
import com.ruoyi.system.mapper.ThunderObservationMapper;
import com.ruoyi.system.mapper.ThunderGovernanceRunMapper;
import com.ruoyi.system.service.IThunderDataGovernanceService;
import com.ruoyi.system.service.governance.ThunderGovernanceAuditService;
import com.ruoyi.system.service.governance.ThunderGovernanceBatchExecutor;
import com.ruoyi.system.service.governance.ThunderGovernanceConfirmationStore;
import com.ruoyi.system.service.governance.ThunderGovernanceLock;

/**
 * 企业数据治理协调器：预览冻结范围、一次性确认、跨实例互斥、分批事务和持续审计。
 * <p>清理是不可逆操作；默认禁用调度，且手工执行必须先由同一管理员获取预览令牌。</p>
 */
@Service
public class ThunderDataGovernanceServiceImpl implements IThunderDataGovernanceService
{
    private static final Logger log = LoggerFactory.getLogger(ThunderDataGovernanceServiceImpl.class);
    private static final DateTimeFormatter DB_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Value("${thunder.governance.observation-retention-days:90}") private int observationRetentionDays;
    @Value("${thunder.governance.event-retention-days:180}") private int eventRetentionDays;
    @Value("${thunder.governance.alert-retention-days:365}") private int alertRetentionDays;
    @Value("${thunder.governance.batch-size:1000}") private int batchSize;
    @Value("${thunder.governance.cron:-}") private String governanceCron;
    @Value("${thunder.governance.scheduled-enabled:false}") private boolean scheduledEnabled;

    @Autowired private ThunderObservationMapper observationMapper;
    @Autowired private ThunderLightningEventMapper eventMapper;
    @Autowired private ThunderAlertMapper alertMapper;
    @Autowired private ThunderGovernanceConfirmationStore confirmationStore;
    @Autowired private ThunderGovernanceLock governanceLock;
    @Autowired private ThunderGovernanceBatchExecutor batchExecutor;
    @Autowired private ThunderGovernanceAuditService auditService;
    @Autowired private ThunderGovernanceRunMapper governanceRunMapper;

    /**
     * 创建只读计划并签发令牌。
     * @param operatorUserId 当前已认证管理员，令牌只能由同一用户消费
     * @return 截止时间、预览行数、高水位、令牌及有效期
     */
    @Override
    public Map<String, Object> preview(Long operatorUserId)
    {
        if (operatorUserId == null)
        {
            throw new ServiceException("无法识别数据治理操作人");
        }
        ThunderGovernancePlan plan = createPlan(operatorUserId);
        String token = confirmationStore.issue(plan);
        Map<String, Object> result = planView(plan);
        result.put("confirmationToken", token);
        result.put("confirmationExpiresInSeconds", confirmationStore.getConfirmationTtlSeconds());
        result.put("warning", "执行后不可恢复；确认备份可用且预览范围正确后再提交令牌");
        return result;
    }

    /**
     * 消费一次性令牌后执行手工治理；令牌校验、锁获取或审计创建失败时不会开始删除。
     */
    @Override
    public Map<String, Object> clean(ThunderGovernanceCleanRequest request, Long operatorUserId)
    {
        String owner = "manual:" + UUID.randomUUID();
        if (!governanceLock.acquire(owner))
        {
            throw new ServiceException("已有数据治理任务运行，请稍后重新预览");
        }
        try
        {
            ThunderGovernancePlan plan = confirmationStore.consume(request.getConfirmationToken(), operatorUserId);
            return execute(plan, "MANUAL", operatorUserId, owner);
        }
        finally
        {
            governanceLock.release(owner);
        }
    }

    /**
     * 可选的无人值守入口。必须同时显式启用 scheduled-enabled 并配置非“-”cron；默认永不运行。
     */
    @Scheduled(cron = "${thunder.governance.cron:-}")
    public void scheduledClean()
    {
        if (!scheduledEnabled)
        {
            return;
        }
        String owner = "scheduled:" + UUID.randomUUID();
        if (!governanceLock.acquire(owner))
        {
            log.info("跳过本次数据治理调度：其他实例正在执行");
            return;
        }
        try
        {
            execute(createPlan(null), "SCHEDULED", null, owner);
        }
        catch (Exception exception)
        {
            log.error("定时数据治理失败", exception);
        }
        finally
        {
            governanceLock.release(owner);
        }
    }

    @Override
    public Map<String, Object> status()
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("observationRetentionDays", observationRetentionDays);
        result.put("eventRetentionDays", eventRetentionDays);
        result.put("alertRetentionDays", alertRetentionDays);
        result.put("batchSize", batchSize);
        result.put("cron", governanceCron);
        result.put("scheduled", scheduledEnabled && !"-".equals(governanceCron));
        result.put("requiresManualPreview", true);
        return result;
    }

    /** 只读查询治理审计；分页限制由调用控制器的 PageHelper 上下文施加。 */
    @Override
    public List<ThunderGovernanceRun> selectRuns(ThunderGovernanceRun filter)
    {
        return governanceRunMapper.selectRuns(filter == null ? new ThunderGovernanceRun() : filter);
    }

    /** 创建包含各表预览统计和最大主键的不可扩张计划。 */
    private ThunderGovernancePlan createPlan(Long operatorUserId)
    {
        LocalDateTime now = LocalDateTime.now();
        ThunderGovernancePlan plan = new ThunderGovernancePlan();
        plan.setOperatorUserId(operatorUserId);
        plan.setObservationBefore(format(now.minusDays(observationRetentionDays)));
        plan.setEventBefore(format(now.minusDays(eventRetentionDays)));
        plan.setAlertBefore(format(now.minusDays(alertRetentionDays)));
        plan.setObservation(boundary(observationMapper.selectGovernanceBoundary(plan.getObservationBefore())));
        plan.setEvent(boundary(eventMapper.selectGovernanceBoundary(plan.getEventBefore())));
        plan.setClearedAlert(boundary(alertMapper.selectGovernanceBoundary(plan.getAlertBefore())));
        plan.setPreviewedAt(new Date());
        return plan;
    }

    /** 执行冻结计划，并在每个已提交批次后以独立事务刷新审计进度。 */
    private Map<String, Object> execute(ThunderGovernancePlan plan, String triggerType,
            Long requestedBy, String lockOwner)
    {
        ThunderGovernanceRun run = newRun(plan, triggerType, requestedBy);
        auditService.start(run);
        try
        {
            purge(lockOwner, plan.getObservation(),
                    () -> batchExecutor.deleteObservationBatch(run.getRunId(), plan.getObservationBefore(),
                            plan.getObservation().getMaxId(), batchSize),
                    value -> run.setObservationDeletedCount(value));
            purge(lockOwner, plan.getEvent(),
                    () -> batchExecutor.deleteEventBatch(run.getRunId(), plan.getEventBefore(),
                            plan.getEvent().getMaxId(), batchSize),
                    value -> run.setEventDeletedCount(value));
            purge(lockOwner, plan.getClearedAlert(),
                    () -> batchExecutor.deleteAlertBatch(run.getRunId(), plan.getAlertBefore(),
                            plan.getClearedAlert().getMaxId(), batchSize),
                    value -> run.setAlertDeletedCount(value));
            auditService.succeed(run);
            log.info("数据治理完成 runCode={} observation={} event={} alert={}", run.getRunCode(),
                    run.getObservationDeletedCount(), run.getEventDeletedCount(), run.getAlertDeletedCount());
            return resultView(run);
        }
        catch (Exception exception)
        {
            run.setErrorMessage(shortMessage(exception));
            try
            {
                auditService.fail(run);
            }
            catch (Exception auditException)
            {
                exception.addSuppressed(auditException);
            }
            log.error("数据治理失败 runCode={}，部分已提交批次不可自动回滚", run.getRunCode(), exception);
            throw new ServiceException("数据治理失败，运行编号 " + run.getRunCode() + "，请核对审计记录后重新预览");
        }
    }

    /** 循环提交单表小批次；锁续期失败或审计进度无法记录时立即停止。 */
    private void purge(String lockOwner, ThunderGovernanceBoundary boundary, BatchDelete operation,
            LongConsumer counterSetter)
    {
        if (boundary.getRowCount() == 0 || boundary.getMaxId() == null)
        {
            return;
        }
        long deleted = 0;
        while (true)
        {
            governanceLock.renew(lockOwner);
            int rows = operation.delete();
            if (rows < 0 || rows > batchSize)
            {
                throw new ServiceException("数据治理批次返回异常行数");
            }
            deleted += rows;
            counterSetter.accept(deleted);
            if (rows < batchSize)
            {
                return;
            }
        }
    }

    private ThunderGovernanceRun newRun(ThunderGovernancePlan plan, String triggerType, Long requestedBy)
    {
        ThunderGovernanceRun run = new ThunderGovernanceRun();
        run.setRunCode("GOV-" + UUID.randomUUID().toString().replace("-", ""));
        run.setTriggerType(triggerType);
        run.setRequestedBy(requestedBy);
        run.setObservationBefore(plan.getObservationBefore());
        run.setEventBefore(plan.getEventBefore());
        run.setAlertBefore(plan.getAlertBefore());
        run.setObservationPreviewCount(plan.getObservation().getRowCount());
        run.setEventPreviewCount(plan.getEvent().getRowCount());
        run.setAlertPreviewCount(plan.getClearedAlert().getRowCount());
        return run;
    }

    private Map<String, Object> planView(ThunderGovernancePlan plan)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("previewedAt", plan.getPreviewedAt());
        result.put("observationBefore", plan.getObservationBefore());
        result.put("eventBefore", plan.getEventBefore());
        result.put("alertBefore", plan.getAlertBefore());
        result.put("observation", plan.getObservation());
        result.put("event", plan.getEvent());
        result.put("clearedAlert", plan.getClearedAlert());
        return result;
    }

    private Map<String, Object> resultView(ThunderGovernanceRun run)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("runCode", run.getRunCode());
        result.put("observationDeleted", run.getObservationDeletedCount());
        result.put("eventDeleted", run.getEventDeletedCount());
        result.put("clearedAlertDeleted", run.getAlertDeletedCount());
        result.put("status", "SUCCEEDED");
        return result;
    }

    private static ThunderGovernanceBoundary boundary(ThunderGovernanceBoundary value)
    {
        return value == null ? new ThunderGovernanceBoundary() : value;
    }

    private static String format(LocalDateTime value)
    {
        return value.format(DB_TIME_FORMATTER);
    }

    private static String shortMessage(Exception exception)
    {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) message = exception.getClass().getSimpleName();
        return message.length() <= 1000 ? message : message.substring(0, 1000);
    }

    @FunctionalInterface
    private interface BatchDelete
    {
        int delete();
    }
}
