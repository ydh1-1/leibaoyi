# =====================================================================
# Thunder V1 Phase-1 - Local MySQL 8 Final Verification Script
#
# Security design:
#   1. Uses MySQL login-path (thunder-v1-test); password never written to any file.
#   2. Operates ONLY on the isolated test DB: ruoyi_vue_thunder_v1_test.
#   3. DROP is performed only after the DB name is confirmed by the user.
#   4. Backup uses mysqldump --login-path, written to sql/backup/ (gitignored).
#   5. Never reads .mylogin.cnf content; never prints passwords.
#   6. Never touches the development DB with DROP/ALTER/DELETE/UPDATE/TRUNCATE.
#
# Usage:
#   1. Configure login-path once (step 0 below; enter password only in this terminal).
#   2. Run this script from the project root.
# =====================================================================

$ErrorActionPreference = "Stop"

# ---------- The ONLY database this script may modify ----------
$TestDb    = "ruoyi_vue_thunder_v1_test"
$LoginPath = "thunder-v1-test"
# Script lives in docs\ ; SQL files live in the project root sql\ .
$ProjectRoot = Split-Path $PSScriptRoot -Parent
$SqlDir      = Join-Path $ProjectRoot "sql"
$BackupDir   = Join-Path $SqlDir "backup"

# MySQL 8.4 install path; adjust if needed, otherwise fall back to PATH
$MySqlBin = "C:\Program Files\MySQL\MySQL Server 8.4\bin"

function Invoke-MySql {
    param([string]$Db, [string]$Sql)
    $mysqlArgs = @("--login-path=$LoginPath", "--default-character-set=utf8mb4")
    if ($Db) { $mysqlArgs += $Db }
    if ($Sql) { $mysqlArgs += @("-e", $Sql) }
    $exe = Join-Path $MySqlBin "mysql.exe"
    if (-not (Test-Path $exe)) { $exe = "mysql.exe" }
    & $exe @mysqlArgs
    if ($LASTEXITCODE -ne 0) { throw "mysql failed: $Sql" }
}

function Invoke-SqlFile {
    param([string]$Db, [string]$File)
    $exe = Join-Path $MySqlBin "mysql.exe"
    if (-not (Test-Path $exe)) { $exe = "mysql.exe" }
    # Use the mysql client's SOURCE command to read the SQL file inside the client,
    # avoiding PowerShell Get-Content encoding mangling of UTF-8 (Chinese comments).
    # Backslashes must be converted to forward slashes for the SOURCE path.
    $forwardFile = $File.Replace("\", "/")
    & $exe --login-path=$LoginPath --default-character-set=utf8mb4 $Db `
        --execute="SOURCE $forwardFile"
    if ($LASTEXITCODE -ne 0) { throw "SQL file failed: $File" }
}

# ---------- 0. Configure login-path (first time only) ----------
Write-Host "===== 0. Configure login-path ====="
$EditorExe = Join-Path $MySqlBin "mysql_config_editor.exe"
if (-not (Test-Path $EditorExe)) { $EditorExe = "mysql_config_editor.exe" }
& $EditorExe print --login-path=$LoginPath *> $null
if ($LASTEXITCODE -ne 0) {
    Write-Host "Enter MySQL root password now (stored only in the local MySQL credential store, not in any project file):"
    & $EditorExe set --login-path=$LoginPath --host=localhost --port=3306 --user=root --password
    if ($LASTEXITCODE -ne 0) { throw "login-path setup failed" }
} else {
    Write-Host "login-path '$LoginPath' already exists; skipping setup."
}

# ---------- 1. Connection check ----------
Write-Host "===== 1. Connection check ====="
Invoke-MySql $null "SELECT VERSION(), CURRENT_USER();"

# ---------- 1b. Read-only recon, then report ----------
Write-Host "===== 1b. Read-only recon ====="
Invoke-MySql $null "SHOW DATABASES;"
Write-Host "--- Is test DB present? ---"
Invoke-MySql $null "SELECT SCHEMA_NAME FROM information_schema.SCHEMATA WHERE SCHEMA_NAME='$TestDb';"

Write-Host ""
Write-Host "Read-only recon finished. Review the output above, then press Enter to continue."
Read-Host

# ---------- 2. Backup development DB (read-only dump) ----------
Write-Host "===== 2. Backup development DB ====="
New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
# Dev DB is read from the project's datasource config (default ryyvue for RuoYi).
# Only read/dump is performed; it is never modified.
$devDb      = "ryvue"   # CONFIRM this matches your dev DB (SHOW DATABASES output above)
$backupFile = Join-Path $BackupDir ("dev_backup_" + (Get-Date -Format "yyyyMMdd_HHmmss") + ".sql")
$dumpExe = Join-Path $MySqlBin "mysqldump.exe"
if (-not (Test-Path $dumpExe)) { $dumpExe = "mysqldump.exe" }
& $dumpExe --login-path=$LoginPath --default-character-set=utf8mb4 --single-transaction --routines --triggers $devDb *> $backupFile
if ($LASTEXITCODE -ne 0) { throw "backup failed" }
Write-Host "Backup written: $backupFile"
$size = (Get-Item $backupFile).Length
Write-Host "Backup size: $size bytes"
if ($size -le 0) { throw "backup file is empty; aborting" }

# ---------- 3. Rebuild test DB ----------
Write-Host "===== 3. Rebuild test DB ====="
# Check whether the test DB already exists before any DROP.
$existingDb = Invoke-MySql $null "SELECT SCHEMA_NAME FROM information_schema.SCHEMATA WHERE SCHEMA_NAME='$TestDb';"
if ($existingDb -and $existingDb.Trim().Length -gt 0) {
    Write-Host "Test DB '$TestDb' EXISTS. To continue it will be DROPPED and recreated."
    $confirmDb = Read-Host "Type the full test DB name to confirm DROP [$TestDb]"
    $confirmDb = $confirmDb.Trim()
    if ($confirmDb -ne $TestDb) {
        throw "DB name mismatch; aborting. Test DB must be exactly: $TestDb"
    }
    Invoke-MySql $null "DROP DATABASE IF EXISTS $TestDb;"
} else {
    Write-Host "Test DB '$TestDb' does NOT exist; skipping DROP (safe)."
    $confirmCreate = Read-Host "Type Y to create the test DB [$TestDb]"
    $confirmCreate = $confirmCreate.Trim()
    if ($confirmCreate -ne "Y" -and $confirmCreate -ne "y") {
        throw "Creation not confirmed; aborting."
    }
}
Invoke-MySql $null "CREATE DATABASE $TestDb CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"

# ---------- 4. Import baseline SQL ----------
Write-Host "===== 4. Import baseline SQL ====="
Invoke-SqlFile $TestDb (Join-Path $SqlDir "ry_20260417.sql")
Invoke-SqlFile $TestDb (Join-Path $SqlDir "thunder_demo.sql")

Write-Host "--- Pre-change baseline records ---"
Invoke-MySql $TestDb "SHOW TABLES;"
Invoke-MySql $TestDb "SELECT station_code,station_name,status FROM thunder_station ORDER BY station_code;"
Invoke-MySql $TestDb "SELECT device_code,device_name,status FROM thunder_device ORDER BY device_code;"
Invoke-MySql $TestDb "SELECT alarm_level,rule_name,inner_distance,outer_distance,all_clear_minutes FROM thunder_alert_rule ORDER BY alarm_level;"

# ---------- 5/6. First run of schema/seed ----------
Write-Host "===== 5. First run: thunder_v1_schema.sql ====="
Invoke-SqlFile $TestDb (Join-Path $SqlDir "thunder_v1_schema.sql")
Write-Host "===== 6. First run: thunder_v1_seed.sql ====="
Invoke-SqlFile $TestDb (Join-Path $SqlDir "thunder_v1_seed.sql")

# ---------- 7. Verify first run ----------
Write-Host "===== 7. Verify first run ====="
Invoke-MySql $TestDb "SELECT COUNT(*) AS airport_count FROM thunder_airport;"
Invoke-MySql $TestDb "SELECT station_code,station_name,airport_id,status FROM thunder_station ORDER BY station_code;"
Invoke-MySql $TestDb "SELECT device_code,device_name,device_role,status FROM thunder_device ORDER BY device_code;"

# ---------- 8. Second run (idempotency) ----------
Write-Host "===== 8. Second run of schema/seed (idempotency) ====="
Invoke-SqlFile $TestDb (Join-Path $SqlDir "thunder_v1_schema.sql")
Invoke-SqlFile $TestDb (Join-Path $SqlDir "thunder_v1_seed.sql")
Write-Host "Idempotent re-run finished (no error above means OK)."

# ---------- 9. Idempotency checks ----------
Write-Host "===== 9. Idempotency checks ====="
Invoke-MySql $TestDb "SELECT COUNT(*) AS station_total FROM thunder_station;"
Invoke-MySql $TestDb "SELECT COUNT(*) AS airport_total FROM thunder_airport;"
Invoke-MySql $TestDb "SELECT COUNT(*) AS rule_total FROM thunder_alert_rule;"
Invoke-MySql $TestDb "SELECT COUNT(*) AS config_total, COUNT(DISTINCT config_key) AS config_distinct FROM sys_config WHERE config_key LIKE 'thunder.%';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_station LIKE 'airport_id';"

# ---------- 10. SHOW CREATE TABLE ----------
Write-Host "===== 10. SHOW CREATE TABLE ====="
$tables = @("thunder_airport","thunder_device_log","thunder_alert_log","thunder_station","thunder_device","thunder_observation","thunder_lightning_event","thunder_alert","thunder_alert_rule")
foreach ($t in $tables) {
    Write-Host "----- $t -----"
    Invoke-MySql $TestDb "SHOW CREATE TABLE $t\G"
}

# ---------- 11. Seed data checks ----------
Write-Host "===== 11. Seed data checks ====="
Invoke-MySql $TestDb "SELECT airport_code,airport_name,status FROM thunder_airport;"
Invoke-MySql $TestDb "SELECT station_code,station_name,airport_id,status FROM thunder_station ORDER BY station_code;"
Invoke-MySql $TestDb "SELECT device_code,device_name,device_role,status FROM thunder_device ORDER BY device_code;"
Invoke-MySql $TestDb "SELECT alarm_level,level_name,inner_distance,outer_distance,enabled FROM thunder_alert_rule ORDER BY alarm_level;"
Invoke-MySql $TestDb "SELECT COUNT(*) AS config_total, COUNT(DISTINCT config_key) AS config_distinct FROM sys_config WHERE config_key LIKE 'thunder.%';"

# ---------- 12. Rule uniqueness check (must be empty) ----------
Write-Host "===== 12. Rule uniqueness check (must return no rows) ====="
$dup = Invoke-MySql $TestDb "SELECT alarm_level, COUNT(*) AS rule_count FROM thunder_alert_rule GROUP BY alarm_level HAVING COUNT(*) > 1;"
if ($dup -and $dup.Trim().Length -gt 0) {
    throw "Duplicate alarm_level found; aborting. Do not use alarm_level as unique key."
}
Write-Host "alarm_level uniqueness OK (no duplicates)."

# ---------- 13/14. Mapper integration test (official MySQL driver) ----------
Write-Host "===== 13/14. Mapper integration tests (jdbc:mysql:// + com.mysql.cj.jdbc.Driver) ====="
$itPass = Read-Host -Prompt "Enter test-DB password for JDBC integration test (not written to any file)" -AsSecureString
$itPassPlain = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
  [Runtime.InteropServices.Marshal]::SecureStringToBSTR($itPass))
$env:THUNDER_IT_DB_URL      = "jdbc:mysql://localhost:3306/$TestDb"
$env:THUNDER_IT_DB_USER     = "root"
$env:THUNDER_IT_DB_PASSWORD = $itPassPlain
mvn -pl ruoyi-system test -Dtest=ThunderMapperIntegrationTest
if ($LASTEXITCODE -ne 0) { throw "Mapper integration test failed" }

# ---------- 15. Full Maven test ----------
Write-Host "===== 15. Full Maven test ====="
mvn -pl ruoyi-system,ruoyi-admin -am clean test
if ($LASTEXITCODE -ne 0) { throw "Full Maven test failed" }

# ---------- 16/17. Rollback ----------
Write-Host "===== 16/17. Confirm DB and run rollback ====="
Invoke-MySql $TestDb "SELECT DATABASE() AS current_db;"
Invoke-SqlFile $TestDb (Join-Path $SqlDir "thunder_v1_rollback.sql")

# ---------- 18. Rollback verification ----------
Write-Host "===== 18. Rollback verification ====="
Write-Host "--- V1 new tables must be gone ---"
Invoke-MySql $TestDb "SHOW TABLES LIKE 'thunder_airport'; SHOW TABLES LIKE 'thunder_device_log'; SHOW TABLES LIKE 'thunder_alert_log';"
Write-Host "--- Baseline repair columns MUST still exist ---"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_observation LIKE 'source_message_id';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_observation LIKE 'quality_level';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_alert LIKE 'lock_version';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_alert LIKE 'rule_version';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_alert LIKE 'rule_snapshot_json';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_alert LIKE 'evidence_json';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_alert_rule LIKE 'field_clear_ratio';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_alert_rule LIKE 'trigger_consecutive_samples';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_alert_rule LIKE 'clear_consecutive_samples';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_alert_rule LIKE 'rule_version';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_lightning_event LIKE 'source_event_id';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_lightning_event LIKE 'source_message_id';"
Write-Host "--- V1 new columns must be gone ---"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_station LIKE 'airport_id';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_device LIKE 'device_role';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_observation LIKE 'field_change_rate';"
Invoke-MySql $TestDb "SHOW COLUMNS FROM thunder_alert LIKE 'release_type';"
Write-Host "--- Seed data restored ---"
Invoke-MySql $TestDb "SELECT station_code,station_name,status FROM thunder_station ORDER BY station_code;"
Invoke-MySql $TestDb "SELECT device_code,device_name,status FROM thunder_device ORDER BY device_code;"
Invoke-MySql $TestDb "SELECT COUNT(*) AS config_remaining FROM sys_config WHERE config_key LIKE 'thunder.%';"
Invoke-MySql $TestDb "SELECT alarm_level,rule_name,level_name FROM thunder_alert_rule ORDER BY alarm_level;"

# ---------- 19. Reinstall after rollback ----------
Write-Host "===== 19. Reinstall: schema/seed after rollback ====="
Invoke-SqlFile $TestDb (Join-Path $SqlDir "thunder_v1_schema.sql")
Invoke-SqlFile $TestDb (Join-Path $SqlDir "thunder_v1_seed.sql")

# ---------- 20. Final verification ----------
Write-Host "===== 20. Final verification ====="
Invoke-MySql $TestDb "SELECT COUNT(*) AS airport_count FROM thunder_airport;"
Invoke-MySql $TestDb "SELECT station_code,station_name,status FROM thunder_station ORDER BY station_code;"
Invoke-MySql $TestDb "SELECT device_code,device_name,device_role,status FROM thunder_device ORDER BY device_code;"
Invoke-MySql $TestDb "SELECT alarm_level,level_name FROM thunder_alert_rule ORDER BY alarm_level;"
Invoke-MySql $TestDb "SELECT COUNT(*) AS config_total, COUNT(DISTINCT config_key) AS config_distinct FROM sys_config WHERE config_key LIKE 'thunder.%';"

# ---------- Cleanup ----------
Remove-Item Env:THUNDER_IT_DB_PASSWORD -ErrorAction SilentlyContinue
Remove-Item Env:THUNDER_IT_DB_URL -ErrorAction SilentlyContinue
Remove-Item Env:THUNDER_IT_DB_USER -ErrorAction SilentlyContinue
Write-Host "===== Verification flow completed ====="
Write-Host "Test DB: $TestDb"
Write-Host "Backup file: $backupFile"
