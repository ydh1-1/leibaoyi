package com.ruoyi.web.controller.thunder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.service.ThunderDataSource;

/**
 * 数据源状态接口：查看当前所有数据源及启用情况。
 * <p>便于联调时确认当前生效的是模拟源还是真实设备上报。</p>
 */
@RestController
@RequestMapping("/thunder/datasource")
public class ThunderDataSourceController extends BaseController
{
    @Autowired(required = false)
    private List<ThunderDataSource> dataSources;

    @PreAuthorize("@ss.hasRole('admin')")
    @GetMapping("/list")
    public AjaxResult list()
    {
        List<Map<String, Object>> result = new ArrayList<>();
        if (dataSources != null)
        {
            for (ThunderDataSource source : dataSources)
            {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("type", source.getType().getCode());
                item.put("desc", source.getType().getDesc());
                item.put("enabled", source.isEnabled());
                item.put("status", source.status());
                result.add(item);
            }
        }
        return success(result);
    }
}
