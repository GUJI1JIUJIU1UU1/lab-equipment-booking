# DB4：真实 InnoDB 死锁与回滚

## 目标

验证应用的取消事务在真实死锁后先回滚，再使用新事务重试一次；不验证业务状态机（业务状态机已由 H2 覆盖）。

## 数据与前置

- 预约：`900030`，PENDING，设备 `900005`，由 `06-synthetic-reservations.sql` 初始化。
- 验收应用已启动，其他 MySQL 专项已完成。
- 不使用 200 条 ballast，不创建 101 条批量数据。
- 不修改应用锁顺序或调度逻辑。

## 会话

- **A**：应用，发起 `POST /lab/reservations/900030/cancel`。
- **C**：手工 SQL 会话，使用 `lab_acc`，制造锁环。
- **M**：DBA 只读监控会话，需要 `PROCESS` 权限。

## 执行步骤

1. **M 记录基线**
   - `SELECT ... FROM information_schema.INNODB_TRX;`
   - `SHOW ENGINE INNODB STATUS;`

2. **C 建立写锁与预约锁**
   ```sql
   BEGIN;
   UPDATE lab_share_acceptance.lab_reservation
      SET purpose = CONCAT(purpose, '#')
    WHERE reservation_id = 900030;
   SELECT reservation_id, equipment_id, status
     FROM lab_share_acceptance.lab_reservation
    WHERE reservation_id = 900030
      FOR UPDATE;
   ```

3. **A 发起取消**
   - 应用先锁设备 `900005`，再等待预约 `900030`。
   - 此时不返回。

4. **M 记录应用事务 T1**
   - 从 `INNODB_TRX` 找到应用线程 `TH_A` 和事务 `T1`。
   - 确认 `T1` 正在等待 `900030`。

5. **C 申请设备锁，形成环**
   ```sql
   SELECT equipment_id, name, status
     FROM lab_share_acceptance.lab_equipment
    WHERE equipment_id = 900005
      FOR UPDATE;
   ```

6. **M 读取死锁日志**
   - `SHOW ENGINE INNODB STATUS;`
   - 查看 `LATEST DETECTED DEADLOCK` 中被回滚的 `MySQL thread id`：
     - 等于 `TH_A`：应用是牺牲者，继续第 7 步。
     - 不等于 `TH_A`：**INCONCLUSIVE**，不得记 PASS。C 执行 `ROLLBACK`，从第 2 步重试，最多 3 次。

7. **C 回滚**
   ```sql
   ROLLBACK;
   ```

8. **M 验证 T1 回滚与 T2 新事务**
   - `T1` 从 `INNODB_TRX` 消失。
   - 应用开启新事务 `T2`，且 `T1 <> T2`。
   - 应用返回 HTTP 200。

9. **执行核验脚本**
   - `sql/verify/m05-deadlock-retry.sql`。

## 通过标准

- HTTP 200。
- 死锁日志显示应用线程被回滚。
- `T1 <> T2`，且 `T1` 已回滚。
- 最终状态为 `CANCELLED`。
- `cancelled_at` 只有一个值。
- `active_slot IS NULL`。
- `purpose` 不包含 `#`，证明 T1 的写操作已回滚。

## 失败或不确定

- 牺牲者为手工会话：INCONCLUSIVE，重试；不得记 PASS。
- 第二次死锁后仍无限重试：FAIL。
- 返回 5xx：FAIL。
- 出现部分写入或 `purpose` 残留 `#`：FAIL。
- 修改应用锁顺序来“制造”结果：禁止。
