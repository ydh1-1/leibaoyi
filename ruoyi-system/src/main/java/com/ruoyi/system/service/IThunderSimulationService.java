package com.ruoyi.system.service;

import java.util.Map;

/**
 * 雷暴模拟数据源控制接口。
 * <p>模拟器同时实现 {@link ThunderDataSource}（作为数据源之一），
 * 这里提供演示/联调用的启动暂停等控制命令。</p>
 */
public interface IThunderSimulationService
{
    Map<String, Object> status();
    Map<String, Object> start();
    Map<String, Object> pause();
    Map<String, Object> reset();
    Map<String, Object> forceDanger();
}
