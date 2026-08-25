package com.example.optools.exec;

import com.example.optools.config.RunDefaultsProperties;
import com.example.optools.task.BuiltInParameters;
import com.example.optools.task.StepDefinition;
import com.example.optools.task.TaskDefinition;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 目前每個 Step 各自開一筆交易——這是刻意的退化版本，只保證單一 Step 的
 * Task 執行正確。同一 Target 上連續 Step 合併成一筆交易的分組邏輯屬於
 * TransactionPlanner（下一張票），到時候只需要替換分組方式，這裡的
 * 「開 session、guard、commit/rollback、中止後續」骨架不用重寫。
 */
@Component
public class RunExecutor {

    private final TargetSessionFactory sessionFactory;
    private final RunDefaultsProperties defaults;

    public RunExecutor(TargetSessionFactory sessionFactory, RunDefaultsProperties defaults) {
        this.sessionFactory = sessionFactory;
        this.defaults = defaults;
    }

    public RunResult execute(TaskDefinition task, Map<String, String> userParameters, String operator) {
        String runId = UUID.randomUUID().toString();
        Map<String, String> parameters = withBuiltIns(userParameters, operator, runId);

        List<StepResult> results = new ArrayList<>();
        boolean aborted = false;

        for (StepDefinition step : task.steps()) {
            if (aborted) {
                results.add(new StepResult(step.id(), StepStatus.NOT_RUN, 0, null));
                continue;
            }

            StepResult result = executeSingleStepTransaction(step, parameters);
            results.add(result);
            if (result.status() != StepStatus.COMMITTED) {
                aborted = true;
            }
        }

        return new RunResult(runId, overallStatus(results), List.copyOf(results));
    }

    private StepResult executeSingleStepTransaction(StepDefinition step, Map<String, String> parameters) {
        int maxAffectedRows = step.maxAffectedRows() != null ? step.maxAffectedRows() : defaults.maxAffectedRows();
        BoundStatement statement = new BoundStatement(step.sql(), parameters, maxAffectedRows);

        try (TargetSession session = sessionFactory.open(step.target(), defaults.stepTimeout())) {
            int affectedRows;
            try {
                affectedRows = session.execute(statement);
            } catch (TargetExecutionException e) {
                session.rollback();
                return new StepResult(step.id(), StepStatus.FAILED, 0, e.getMessage());
            }

            if (!AffectedRowsGuard.isAllowed(affectedRows, maxAffectedRows)) {
                session.rollback();
                return new StepResult(step.id(), StepStatus.ROLLED_BACK, affectedRows,
                        "影響列數 %d 超過上限 %d".formatted(affectedRows, maxAffectedRows));
            }

            session.commit();
            return new StepResult(step.id(), StepStatus.COMMITTED, affectedRows, null);
        } catch (Exception e) {
            // session 開不起來（例如 Target 連不上）也算這一步失敗。
            return new StepResult(step.id(), StepStatus.FAILED, 0, e.getMessage());
        }
    }

    private static Map<String, String> withBuiltIns(Map<String, String> userParameters, String operator, String runId) {
        Map<String, String> combined = new HashMap<>(userParameters);
        // 放在使用者參數「之後」寫入，就算前端／API 呼叫者硬塞同名鍵值也一定被蓋掉。
        combined.put(BuiltInParameters.OPERATOR, operator);
        combined.put(BuiltInParameters.RUN_ID, runId);
        combined.put(BuiltInParameters.NOW, Instant.now().toString());
        return combined;
    }

    private static RunStatus overallStatus(List<StepResult> results) {
        boolean anyCommitted = results.stream().anyMatch(r -> r.status() == StepStatus.COMMITTED);
        boolean anyFailedOrRolledBack = results.stream()
                .anyMatch(r -> r.status() == StepStatus.FAILED || r.status() == StepStatus.ROLLED_BACK);

        if (anyCommitted && !anyFailedOrRolledBack) {
            return RunStatus.SUCCESS;
        }
        if (anyCommitted) {
            return RunStatus.PARTIAL;
        }
        return RunStatus.FAILED;
    }
}
