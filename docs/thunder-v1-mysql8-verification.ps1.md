# 雷暴监测预警 V1 第一阶段 — 本机 MySQL 8 验收说明（PowerShell）

> 用途：在本机 Windows + MySQL 8 环境，对第一阶段 SQL 与 Mapper 集成测试做最终验收。
> 前提：本机已安装 MySQL 8.x 与 MySQL 命令行客户端，可连接 `root`（或具 DDL 权限账号）。
> 安全：以下命令均不写死密码，密码通过 `Read-Host` 交互输入或环境变量提供。

---

## 0. 准备工作

打开 PowerShell，进入项目根目录：

```powershell
cd C:\Users\admin\Desktop\RuoYi-Vue-master\RuoYi-Vue-master
```

定义变量（交互输入密码，不写死在脚本里）：

```powershell
$mysqlHost = "127.0.0.1"
$mysqlPort = "3306"
$mysqlUser = "root"
$mysqlPass = Read-Host -Prompt "输入 MySQL root 密码" -AsSecureString
$mysqlPassPlain = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
  [Runtime.InteropServices.Marshal]::SecureStringToBSTR($mysqlPass))
```

测试连接：

```powershell
mysql -h $mysqlHost -P $mysqlPort -u $mysqlUser -p$mysqlPassPlain -e "SELECT VERSION();"
```

---

## 1. 备份命令

```powershell
$backupFile = "sql\backup\ryvue_backup_" + (Get-Date -Format "yyyyMMdd_HHmmss") + ".sql"
New-Item -ItemType Directory -Force -Path "sql\backup" | Out-Null
mysql -h $mysqlHost -P $mysqlPort -u $mysqlUser -p$mysqlPassPlain `
  --default-character-set=utf8mb4 < # 目标库名写在你自己的库
# 推荐显式指定库（替换 thunder 为你实际库名）：
mysqldump -h $mysqlHost -P $mysqlPort -u $mysqlUser -p$mysqlPassPlain `
  --default-character-set=utf8mb4 --single-transaction --routines --triggers thunder > $backupFile
Write-Host "备份完成: $backupFile"
```

---

## 2. 创建独立测试数据库

```powershell
$testDb = "thunder_test"
mysql -h $mysqlHost -P $mysqlPort -u $mysqlUser -p$mysqlPassPlain -e "CREATE DATABASE IF NOT EXISTS $testDb CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
```

---

## 3. 导入原始基线 SQL

```powershell
mysql -h $mysqlHost -P $mysqlPort -u $mysqlUser -p$mysqlPassPlain --default-character-set=utf8mb4 $testDb < "sql\ry_20260417.sql"
mysql -h $mysqlHost -P $mysqlPort -u $mysqlUser -p$mysqlPassPlain --default-character-set=utf8mb4 $testDb < "sql\thunder_demo.sql"
```

> `thunder_demo.sql` 假定若依基础表已存在（sys_menu/sys_config 等），故先导入 `ry_20260417.sql`。

---

## 4. 首次执行 schema 和 seed

```powershell
Write-Host "=== 首次执行 schema ==="
mysql -h $mysqlHost -P $mysqlPort -u $mysqlUser -p$mysqlPassPlain --default-character-set=utf8mb4 $testDb < "sql\thunder_v1_schema.sql"
Write-Host "=== 首次执行 seed ==="
mysql -h $mysqlHost -P $mysqlPort -u $mysqlUser -p$mysqlPassPlain --default-character-set=utf8mb4 $testDb < "sql\thunder_v1_seed.sql"
Write-Host "首次执行完成（无 ERROR 输出即通过）"
```

---

## 5. 第二次重复执行（验证幂等）

```powershell
Write-Host "=== 第二次执行 schema ==="
mysql -h $mysqlHost -P $mysqlPort -u $mysqlUser -p$mysqlPassPlain --default-character-set=utf8mb4 $testDb < "sql\thunder_v1_schema.sql"
Write-Host "=== 第二次执行 seed ==="
mysql -h $mysqlHost -P $mysqlPort -u $mysqlUser -p$mysqlPassPlain --default-character-set=utf8mb4 $testDb < "sql\thunder_v1_seed.sql"
Write-Host "幂等验证完成（无重复表/列/数据报错即通过）"
```

---

## 6. SHOW CREATE TABLE 检查

```powershell
$tables = @("thunder_airport","thunder_device_log","thunder_alert_log","thunder_station","thunder_device","thunder_observation","thunder_alert")
foreach ($t in $tables) {
  Write-Host "===== $t ====="
  mysql -h $mysqlHost -P $mysqlPort -u $mysqlUser -p$mysqlPassPlain $testDb -e "SHOW CREATE TABLE $t\G"
}
```

重点核对（应存在且类型/默认值正确）：
- `thunder_airport`：airport_id PK、airport_code UNIQUE
- `thunder_station`：airport_id BIGINT NULL、idx_thunder_station_airport
- `thunder_device`：device_role('PRIMARY')、protocol_type('SIMULATED')、receive_count(0)、communication_error_count(0)
- `thunder_observation`：field_change_rate、nearest_direction
- `thunder_alert`：latest_distance、latest_direction、dispose_*、release_type

---

## 7. 种子数据检查

```powershell
Write-Host "=== 机场（应1个启用）==="
mysql ... $testDb -e "SELECT airport_code,airport_name,status FROM thunder_airport;"
Write-Host "=== 站点（ST001启用关联机场，ST002/003停用）==="
mysql ... $testDb -e "SELECT station_code,station_name,airport_id,status FROM thunder_station ORDER BY station_code;"
Write-Host "=== 设备（TH001启用PRIMARY，其余停用）==="
mysql ... $testDb -e "SELECT device_code,device_name,device_role,status FROM thunder_device ORDER BY device_code;"
Write-Host "=== 规则（4条）==="
mysql ... $testDb -e "SELECT alarm_level,level_name,inner_distance,outer_distance,enabled FROM thunder_alert_rule ORDER BY alarm_level;"
Write-Host "=== sys_config（应11且无重复）==="
mysql ... $testDb -e "SELECT COUNT(*) total, COUNT(DISTINCT config_key) distinct_keys FROM sys_config WHERE config_key LIKE 'thunder.%';"
```

预期：机场 1 条启用；ST001 启用且 airport_id 非空；TH001 PRIMARY；4 条规则（蓝20/30 黄10/20 橙5/10 红0/5）；sys_config 11/11。

---

## 8. Maven 与 Mapper 测试

### 8.1 编译与单测（无需 DB）

```powershell
mvn -pl ruoyi-common,ruoyi-system -am install -DskipTests
mvn -pl ruoyi-system test
```

预期：`Tests run: 39, Failures: 0, Errors: 0, Skipped: 7`（7 个为集成测试，因未设环境变量跳过）。

### 8.2 Mapper 集成测试（需真实 DB）

在 PowerShell 中设置环境变量后运行（指向第 2 步创建的测试库）：

```powershell
$env:THUNDER_IT_DB_URL      = "jdbc:mariadb://127.0.0.1:3306/thunder_test"
$env:THUNDER_IT_DB_USER     = "root"
$env:THUNDER_IT_DB_PASSWORD = $mysqlPassPlain

mvn -pl ruoyi-system test -Dtest=ThunderMapperIntegrationTest
```

预期：`Tests run: 7, Failures: 0, Errors: 0, Skipped: 0`。

> 注意：集成测试使用 MariaDB 驱动连接 MySQL 8 是兼容的（`jdbc:mariadb://` 可连接 MySQL）。若你希望用 `com.mysql.cj.jdbc.Driver`，可将测试类驱动改为 MySQL 驱动并换 URL 前缀，或保持 MariaDB 驱动（推荐，已验证兼容）。

---

## 9. rollback 执行

```powershell
Write-Host "=== 执行 rollback ==="
mysql -h $mysqlHost -P $mysqlPort -u $mysqlUser -p$mysqlPassPlain --default-character-set=utf8mb4 $testDb < "sql\thunder_v1_rollback.sql"
```

---

## 10. 回滚检查

```powershell
Write-Host "=== 3 张新表应不存在 ==="
mysql ... $testDb -e "SHOW TABLES LIKE 'thunder_airport'; SHOW TABLES LIKE 'thunder_device_log'; SHOW TABLES LIKE 'thunder_alert_log';"
Write-Host "=== 新增列应不存在 ==="
mysql ... $testDb -e "SHOW COLUMNS FROM thunder_device LIKE 'device_role'; SHOW COLUMNS FROM thunder_observation LIKE 'field_change_rate'; SHOW COLUMNS FROM thunder_alert LIKE 'release_type';"
Write-Host "=== 站点/设备名称恢复 ==="
mysql ... $testDb -e "SELECT station_code,station_name,status FROM thunder_station ORDER BY station_code;"
mysql ... $testDb -e "SELECT device_code,device_name,status FROM thunder_device ORDER BY device_code;"
Write-Host "=== sys_config thunder.* 应清空 ==="
mysql ... $testDb -e "SELECT COUNT(*) remaining FROM sys_config WHERE config_key LIKE 'thunder.%';"
```

预期：3 新表不存在；device_role/field_change_rate/release_type 等 V1 新增列不存在；ST001 恢复"昌平城区站"、TH001 恢复"昌平城区站组合雷暴仪"且状态恢复 0；sys_config 残留 0。

> 注意：存量基线修复列（source_message_id/quality_level/lock_version/rule_version/rule_snapshot_json/evidence_json、rule 补齐列、event 补齐列）**不回滚删除**，此为本阶段设计意图。

---

## 11. 回滚后重新执行 schema 和 seed

```powershell
Write-Host "=== 重新执行 schema ==="
mysql ... $testDb < "sql\thunder_v1_schema.sql"
Write-Host "=== 重新执行 seed ==="
mysql ... $testDb < "sql\thunder_v1_seed.sql"
Write-Host "=== 复核种子 ==="
mysql ... $testDb -e "SELECT station_code,station_name,status FROM thunder_station ORDER BY station_code;"
Write-Host "=== 重新跑集成测试 ==="
$env:THUNDER_IT_DB_URL      = "jdbc:mariadb://127.0.0.1:3306/thunder_test"
$env:THUNDER_IT_DB_USER     = "root"
$env:THUNDER_IT_DB_PASSWORD = $mysqlPassPlain
mvn -pl ruoyi-system test -Dtest=ThunderMapperIntegrationTest
```

预期：schema/seed 幂等执行无报错；种子数据恢复正确；集成测试 7 项全通过。

---

## 12. 收尾

```powershell
# 清理环境变量（避免密码残留在会话）
Remove-Item Env:THUNDER_IT_DB_PASSWORD -ErrorAction SilentlyContinue
Write-Host "本机 MySQL 8 验收完成"
```

---

## 附：验收记录模板

| 项目 | 结果（通过/失败/跳过） | 备注 |
| --- | --- | --- |
| 备份 | | 备份文件路径 |
| 首次 schema/seed | | 无 ERROR 即通过 |
| 重复执行幂等 | | |
| SHOW CREATE TABLE | | |
| 种子数据 | | |
| mvn ruoyi-system test | | 39 run / 7 skip |
| 集成测试 | | 7 run / 0 fail |
| rollback | | |
| 回滚后复核 | | |
| 回滚后重执行 | | |
