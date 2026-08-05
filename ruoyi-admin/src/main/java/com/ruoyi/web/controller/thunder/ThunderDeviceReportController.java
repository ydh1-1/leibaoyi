package com.ruoyi.web.controller.thunder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONException;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.domain.dto.ThunderAuthenticatedRequest;
import com.ruoyi.system.domain.dto.ThunderDeviceReportRequest;
import com.ruoyi.system.domain.dto.ThunderDeviceReportResult;
import com.ruoyi.system.exception.ThunderDeviceAuthenticationException;
import com.ruoyi.system.exception.ThunderReportConflictException;
import com.ruoyi.system.service.IThunderDataIngestService;
import com.ruoyi.system.service.IThunderDeviceAuthenticationService;
import com.ruoyi.system.service.validation.ThunderDeviceReportValidator;
import com.ruoyi.system.service.monitoring.ThunderMetrics;

/**
 * 真实雷暴设备的安全接入端点。
 * <p>端点在 RuoYi 用户认证之外使用设备专用 HMAC 认证；只有签名、时效、防重放、限流和
 * 强类型校验全部通过后，才进入单一事务接入服务。签名原文及请求头定义见部署文档。</p>
 */
@RestController
@RequestMapping("/api/device")
@Anonymous
public class ThunderDeviceReportController
{
    private static final Logger log = LoggerFactory.getLogger(ThunderDeviceReportController.class);

    @Autowired private IThunderDeviceAuthenticationService authenticationService;
    @Autowired private IThunderDataIngestService ingestService;
    @Autowired private ThunderDeviceReportValidator reportValidator;
    @Autowired private ThunderMetrics metrics;
    @Value("${thunder.ingest.max-payload-bytes:262144}")
    private int maxPayloadBytes;

    /**
     * 接收一条完整设备报文并返回幂等回执。
     * @param timestamp UTC Unix 秒
     * @param nonce 每次请求唯一的随机字符串
     * @param signature HMAC-SHA256 小写十六进制签名
     * @param rawBody 参与签名的原始 JSON 请求体字节
     */
    @PostMapping(value = "/report", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AjaxResult> report(
            @RequestHeader("X-Thunder-Timestamp") String timestamp,
            @RequestHeader("X-Thunder-Nonce") String nonce,
            @RequestHeader("X-Thunder-Signature") String signature,
            @RequestBody byte[] rawBody)
    {
        if (rawBody == null || rawBody.length > maxPayloadBytes)
        {
            return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE)
                    .body(AjaxResult.error(HttpStatus.CONTENT_TOO_LARGE.value(), "设备报文超过大小限制"));
        }
        try
        {
            // 只提取鉴权所需的设备编号；完整字段校验必须在签名通过后执行，避免匿名请求探测校验细节。
            JSONObject envelope = JSON.parseObject(rawBody);
            if (envelope == null)
            {
                throw new IllegalArgumentException("请求体不是有效 JSON 对象");
            }
            String deviceCode = envelope.getString("deviceCode");
            ThunderAuthenticatedRequest authenticated = authenticationService.authenticate(
                    deviceCode, timestamp, nonce, signature, rawBody);
            ThunderDeviceReportRequest request = JSON.parseObject(rawBody, ThunderDeviceReportRequest.class);
            if (request == null)
            {
                throw new IllegalArgumentException("请求体不是有效 JSON 对象");
            }
            reportValidator.validate(request);
            if (!request.getDeviceCode().equals(authenticated.getDevice().getDeviceCode()))
            {
                throw ThunderDeviceAuthenticationException.rejected();
            }
            ThunderDeviceReportResult result = ingestService.ingestDeviceReport(
                    authenticated.getDevice(), request, authenticated.getRequestHash());
            metrics.recordDeviceReport(result.isDuplicate() ? "duplicate" : "accepted");
            return ResponseEntity.ok(AjaxResult.success(result));
        }
        catch (ThunderDeviceAuthenticationException exception)
        {
            if (exception.isRateLimited())
            {
                metrics.recordDeviceReport("rate_limited");
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).header("Retry-After", "60")
                        .body(AjaxResult.error(HttpStatus.TOO_MANY_REQUESTS.value(), "设备请求超过速率限制"));
            }
            metrics.recordDeviceReport("authentication_rejected");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(AjaxResult.error(HttpStatus.UNAUTHORIZED.value(), "设备认证失败"));
        }
        catch (JSONException exception)
        {
            metrics.recordDeviceReport("malformed_json");
            return ResponseEntity.badRequest()
                    .body(AjaxResult.error(HttpStatus.BAD_REQUEST.value(), "请求体不是有效 JSON 对象"));
        }
        catch (IllegalArgumentException exception)
        {
            metrics.recordDeviceReport("validation_rejected");
            return ResponseEntity.badRequest().body(AjaxResult.error(HttpStatus.BAD_REQUEST.value(), exception.getMessage()));
        }
        catch (ThunderReportConflictException exception)
        {
            metrics.recordDeviceReport("idempotency_conflict");
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(AjaxResult.error(HttpStatus.CONFLICT.value(), exception.getMessage()));
        }
        catch (Exception exception)
        {
            metrics.recordDeviceReport("server_error");
            log.error("设备报文处理失败", exception);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(AjaxResult.error(HttpStatus.INTERNAL_SERVER_ERROR.value(), "设备报文处理失败"));
        }
    }
}
