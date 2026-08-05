package com.ruoyi.system.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.datasource.pooled.PooledDataSource;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import com.ruoyi.system.domain.ThunderAirport;
import com.ruoyi.system.domain.ThunderAlert;
import com.ruoyi.system.domain.ThunderAlertLog;
import com.ruoyi.system.domain.ThunderDevice;
import com.ruoyi.system.domain.ThunderDeviceLog;
import com.ruoyi.system.domain.ThunderGovernanceBoundary;
import com.ruoyi.system.domain.ThunderObservation;
import com.ruoyi.system.domain.ThunderStation;

/**
 * 雷暴 Mapper 集成测试（真实数据库）。
 *
 * <p>运行条件：通过环境变量提供测试数据库连接，未配置时显式跳过（不会伪装为通过）：</p>
 * <pre>
 *   THUNDER_IT_DB_URL      = jdbc:mysql://127.0.0.1:3306/thunder_test     （本机 MySQL 8）
 *                         或 jdbc:mariadb://127.0.0.1:3306/thunder_test   （沙箱 MariaDB）
 *   THUNDER_IT_DB_USER     = root
 *   THUNDER_IT_DB_PASSWORD =
 * </pre>
 *
 * <p>驱动按 URL 前缀自动选择：jdbc:mysql:// → com.mysql.cj.jdbc.Driver；jdbc:mariadb:// → org.mariadb.jdbc.Driver。
 * 测试结果只代表实际连接的数据库实例；MariaDB 沙箱验证结果不得被描述为 MySQL 8 验收结果。</p>
 *
 * <p>测试前需在目标库执行：ry_20260417.sql → thunder_demo.sql → thunder_v1_schema.sql → thunder_v1_seed.sql。</p>
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@EnabledIfEnvironmentVariable(named = "THUNDER_IT_DB_URL", matches = ".+")
class ThunderMapperIntegrationTest
{
    private static SqlSessionFactory factory;

    @BeforeAll
    static void setUp() throws Exception
    {
        String url = System.getenv("THUNDER_IT_DB_URL");
        String user = System.getenv("THUNDER_IT_DB_USER");
        String password = System.getenv("THUNDER_IT_DB_PASSWORD");

        // 根据 URL 前缀选择 JDBC 驱动：
        //   jdbc:mysql://    -> 官方 MySQL 驱动 com.mysql.cj.jdbc.Driver（本机 MySQL 8 验收）
        //   jdbc:mariadb://  -> MariaDB 驱动 org.mariadb.jdbc.Driver（沙箱 MariaDB 验证）
        // 测试结果只代表所连接的数据库实例，不得将 MariaDB 结果描述为 MySQL 8 结果。
        String driver;
        if (url.startsWith("jdbc:mysql:"))
        {
            driver = "com.mysql.cj.jdbc.Driver";
        }
        else if (url.startsWith("jdbc:mariadb:"))
        {
            driver = "org.mariadb.jdbc.Driver";
        }
        else
        {
            throw new IllegalStateException("不支持的 THUNDER_IT_DB_URL 前缀，应使用 jdbc:mysql:// 或 jdbc:mariadb://");
        }

        PooledDataSource ds = new PooledDataSource(driver, url, user, password);
        Environment env = new Environment("it", new JdbcTransactionFactory(), ds);
        Configuration cfg = new Configuration(env);
        cfg.setMapUnderscoreToCamelCase(true);

        cfg.getTypeAliasRegistry().registerAlias("ThunderAirport", ThunderAirport.class);
        cfg.getTypeAliasRegistry().registerAlias("ThunderStation", ThunderStation.class);
        cfg.getTypeAliasRegistry().registerAlias("ThunderDevice", ThunderDevice.class);
        cfg.getTypeAliasRegistry().registerAlias("ThunderObservation", ThunderObservation.class);
        cfg.getTypeAliasRegistry().registerAlias("ThunderAlert", ThunderAlert.class);
        cfg.getTypeAliasRegistry().registerAlias("ThunderDeviceLog", ThunderDeviceLog.class);
        cfg.getTypeAliasRegistry().registerAlias("ThunderAlertLog", ThunderAlertLog.class);
        cfg.getTypeAliasRegistry().registerAlias("ThunderGovernanceBoundary", ThunderGovernanceBoundary.class);

        String[] xmls = {
            "mapper/thunder/ThunderAirportMapper.xml",
            "mapper/thunder/ThunderStationMapper.xml",
            "mapper/thunder/ThunderDeviceMapper.xml",
            "mapper/thunder/ThunderObservationMapper.xml",
            "mapper/thunder/ThunderAlertMapper.xml",
            "mapper/thunder/ThunderDeviceLogMapper.xml",
            "mapper/thunder/ThunderAlertLogMapper.xml"
        };
        for (String xml : xmls)
        {
            try (InputStream in = Resources.getResourceAsStream(xml))
            {
                assertNotNull(in, "Mapper XML 必须存在于测试 classpath: " + xml);
                XMLMapperBuilder builder = new XMLMapperBuilder(in, cfg, xml, cfg.getSqlFragments());
                builder.parse();
            }
        }
        factory = new SqlSessionFactoryBuilder().build(cfg);
    }

    // ---------- ThunderAirportMapper CRUD ----------

    @Test
    @Order(1)
    void airportCrud()
    {
        try (SqlSession session = factory.openSession())
        {
            ThunderAirportMapper mapper = session.getMapper(ThunderAirportMapper.class);
            ThunderAirport ap = new ThunderAirport();
            ap.setAirportCode("AP_IT");
            ap.setAirportName("集成测试机场");
            ap.setLongitude(new BigDecimal("116.23"));
            ap.setLatitude(new BigDecimal("40.22"));
            ap.setAddress("测试地址");
            ap.setStatus("0");
            assertEquals(1, mapper.insertThunderAirport(ap));
            assertNotNull(ap.getAirportId());

            ThunderAirport found = mapper.selectThunderAirportById(ap.getAirportId());
            assertNotNull(found);
            assertEquals("AP_IT", found.getAirportCode());
            assertEquals("集成测试机场", found.getAirportName());
            assertEquals("0", found.getStatus());

            found.setAirportName("改名机场");
            assertEquals(1, mapper.updateThunderAirport(found));
            assertEquals("改名机场", mapper.selectThunderAirportById(ap.getAirportId()).getAirportName());

            ThunderAirport q = new ThunderAirport();
            q.setAirportCode("AP_IT");
            assertTrue(mapper.selectThunderAirportList(q).size() >= 1);

            assertEquals(1, mapper.deleteThunderAirportById(ap.getAirportId()));
            assertNull(mapper.selectThunderAirportById(ap.getAirportId()));
            session.commit();
        }
    }

    // ---------- ThunderStationMapper 字段映射 ----------

    @Test
    @Order(2)
    void stationFieldMapping()
    {
        try (SqlSession session = factory.openSession())
        {
            ThunderStationMapper mapper = session.getMapper(ThunderStationMapper.class);
            ThunderStation f = new ThunderStation();
            f.setStationCode("ST001");
            List<ThunderStation> list = mapper.selectThunderStationList(f);
            assertTrue(list != null && !list.isEmpty(), "seed 应存在 ST001");
            ThunderStation st = list.get(0);

            assertNotNull(st.getAirportId(), "airport_id 应已映射");
            assertEquals("机场雷暴监测站01", st.getStationName(), "seed 已改名");

            List<ThunderStation> byAirport = mapper.selectEnabledByAirport(st.getAirportId());
            assertTrue(byAirport != null && byAirport.stream()
                .anyMatch(x -> "ST001".equals(x.getStationCode())), "selectEnabledByAirport 应返回 ST001");
        }
    }

    // ---------- ThunderDeviceMapper 字段映射 ----------

    @Test
    @Order(3)
    void deviceFieldMapping()
    {
        try (SqlSession session = factory.openSession())
        {
            ThunderDeviceMapper mapper = session.getMapper(ThunderDeviceMapper.class);
            ThunderDevice f = new ThunderDevice();
            f.setDeviceCode("TH001");
            List<ThunderDevice> list = mapper.selectThunderDeviceList(f);
            assertTrue(list != null && !list.isEmpty(), "seed 应存在 TH001");
            ThunderDevice dv = list.get(0);

            assertEquals("PRIMARY", dv.getDeviceRole(), "device_role 应映射 PRIMARY");
            assertEquals("SIMULATED", dv.getProtocolType(), "protocol_type 应映射 SIMULATED");

            ThunderDevice primary = mapper.selectPrimaryByStation(dv.getStationId());
            assertNotNull(primary);
            assertEquals("TH001", primary.getDeviceCode());

            assertEquals(1, mapper.incrementReceiveCount(dv.getDeviceId()));
            ThunderDevice after = mapper.selectThunderDeviceById(dv.getDeviceId());
            assertNotNull(after.getReceiveCount());
            assertTrue(after.getReceiveCount() >= 1, "receive_count 应递增");
            session.commit();
        }
    }

    // ---------- ThunderObservationMapper 新字段映射 ----------

    @Test
    @Order(4)
    void observationFieldMapping()
    {
        try (SqlSession session = factory.openSession())
        {
            ThunderObservationMapper mapper = session.getMapper(ThunderObservationMapper.class);
            ThunderDeviceMapper deviceMapper = session.getMapper(ThunderDeviceMapper.class);
            ThunderDevice f = new ThunderDevice();
            f.setDeviceCode("TH001");
            ThunderDevice dv = deviceMapper.selectThunderDeviceList(f).get(0);

            ThunderObservation ob = new ThunderObservation();
            ob.setStationId(dv.getStationId());
            ob.setDeviceId(dv.getDeviceId());
            ob.setElectricField(new BigDecimal("1200"));
            ob.setFieldChangeRate(new BigDecimal("15.5"));
            ob.setStrikeCount1min(2);
            ob.setNearestDistance(new BigDecimal("8.6"));
            ob.setNearestDirection("西北");
            ob.setThunderLevel(3);
            ob.setSimulationState("CLEAR");
            ob.setQualityLevel("A");
            ob.setCollectTime(new Date());
            mapper.insertThunderObservation(ob);

            ThunderObservation latest = mapper.selectLatestByDevice(dv.getDeviceId());
            assertNotNull(latest);
            assertEquals(0, latest.getFieldChangeRate().compareTo(new BigDecimal("15.5")),
                "field_change_rate 应映射");
            assertEquals("西北", latest.getNearestDirection(), "nearest_direction 应映射");
            session.commit();
        }
    }

    // ---------- ThunderAlertMapper 新字段映射 ----------

    @Test
    @Order(5)
    void alertFieldMapping() throws java.sql.SQLException
    {
        try (SqlSession session = factory.openSession())
        {
            ThunderAlertMapper mapper = session.getMapper(ThunderAlertMapper.class);
            ThunderDeviceMapper deviceMapper = session.getMapper(ThunderDeviceMapper.class);
            ThunderDevice f = new ThunderDevice();
            f.setDeviceCode("TH001");
            ThunderDevice dv = deviceMapper.selectThunderDeviceList(f).get(0);

            ThunderAlert al = new ThunderAlert();
            al.setAlertCode("ALT_IT_" + System.currentTimeMillis());
            al.setStationId(dv.getStationId());
            al.setDeviceId(dv.getDeviceId());
            al.setAlarmLevel(3);
            al.setAlarmType("LIGHTNING_DISTANCE");
            al.setAlarmContent("橙色：距离 8.6 km");
            al.setLatestDistance(new BigDecimal("8.6"));
            al.setLatestDirection("西北");
            al.setDisposeStatus("PENDING");
            al.setAlertStatus("ACTIVE");
            al.setFirstEventTime(new Date());
            al.setActiveTime(new Date());
            al.setLastEventTime(new Date());
            al.setLockVersion(0);
            mapper.insertThunderAlert(al);

            ThunderAlert found = mapper.selectThunderAlertById(al.getAlertId());
            assertNotNull(found);
            assertEquals(0, found.getLatestDistance().compareTo(new BigDecimal("8.6")),
                "latest_distance 应映射");
            assertEquals("西北", found.getLatestDirection(), "latest_direction 应映射");
            assertEquals("PENDING", found.getDisposeStatus(), "dispose_status 应映射");

            ThunderAlert openWeather = mapper.selectOpenWeatherAlertByDevice(dv.getDeviceId());
            assertNotNull(openWeather, "selectOpenWeatherAlertByDevice 应返回活动雷暴告警");
            assertEquals(al.getAlertId(), openWeather.getAlertId());

            // 清理测试告警
            session.commit();
            try (java.sql.Statement stmt = session.getConnection().createStatement())
            {
                stmt.executeUpdate("DELETE FROM thunder_alert WHERE alert_id=" + al.getAlertId());
            }
        }
    }

    // ---------- ThunderDeviceLogMapper CRUD ----------

    @Test
    @Order(6)
    void deviceLogCrud()
    {
        try (SqlSession session = factory.openSession())
        {
            ThunderDeviceLogMapper mapper = session.getMapper(ThunderDeviceLogMapper.class);
            ThunderDeviceMapper deviceMapper = session.getMapper(ThunderDeviceMapper.class);
            ThunderDevice f = new ThunderDevice();
            f.setDeviceCode("TH001");
            ThunderDevice dv = deviceMapper.selectThunderDeviceList(f).get(0);

            ThunderDeviceLog dl = new ThunderDeviceLog();
            dl.setDeviceId(dv.getDeviceId());
            dl.setLogType("ONLINE");
            dl.setLogLevel("INFO");
            dl.setLogContent("设备上线");
            dl.setEventTime(new Date());
            mapper.insertThunderDeviceLog(dl);
            assertNotNull(dl.getLogId());

            ThunderDeviceLog found = mapper.selectThunderDeviceLogById(dl.getLogId());
            assertNotNull(found);
            assertEquals("ONLINE", found.getLogType());
            assertEquals("设备上线", found.getLogContent());

            assertTrue(mapper.selectByDevice(dv.getDeviceId(), 10).size() >= 1);
            assertEquals(1, mapper.deleteThunderDeviceLogById(dl.getLogId()));
            session.commit();
        }
    }

    // ---------- ThunderAlertLogMapper CRUD ----------

    @Test
    @Order(7)
    void alertLogCrud()
    {
        try (SqlSession session = factory.openSession())
        {
            ThunderAlertLogMapper mapper = session.getMapper(ThunderAlertLogMapper.class);
            ThunderDeviceMapper deviceMapper = session.getMapper(ThunderDeviceMapper.class);
            ThunderDevice f = new ThunderDevice();
            f.setDeviceCode("TH001");
            ThunderDevice dv = deviceMapper.selectThunderDeviceList(f).get(0);

            ThunderAlertLog log = new ThunderAlertLog();
            log.setAlertId(999L);
            log.setDeviceId(dv.getDeviceId());
            log.setAction("NEW");
            log.setFromLevel(0);
            log.setToLevel(3);
            log.setAlarmLevel(3);
            log.setContent("新建橙色告警");
            log.setOperator("system");
            mapper.insertThunderAlertLog(log);
            assertNotNull(log.getLogId());

            ThunderAlertLog found = mapper.selectThunderAlertLogById(log.getLogId());
            assertNotNull(found);
            assertEquals("NEW", found.getAction());
            assertEquals(3, found.getToLevel());
            assertEquals("system", found.getOperator());

            assertTrue(mapper.selectByAlert(999L, 10).size() >= 1);
            assertEquals(1, mapper.deleteThunderAlertLogById(log.getLogId()));
            session.commit();
        }
    }
}
