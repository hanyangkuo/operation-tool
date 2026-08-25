package com.example.optools.exec;

import com.example.optools.config.RunDefaultsProperties;
import com.example.optools.guard.AffectedRowsGuard;
import com.example.optools.plan.TransactionPlanner;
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

        List<List<StepDefinition>> transactions = TransactionPlanner.plan(task.steps());
        List<StepResult> results = new ArrayList<>();
        boolean aborted = false;

        for (List<StepDefinition> transaction : transactions) {
            if (aborted) {
                for (StepDefinition step : transaction) {
                    results.add(new StepResult(step.id(), StepStatus.NOT_RUN, 0, null));
                }
                continue;
            }

            TransactionOutcome outcome = executeTransaction(transaction, parameters);
            results.addAll(outcome.results());
            if (!outcome.committed()) {
                aborted = true;
            }
        }

        return new RunResult(runId, overallStatus(results), List.copyOf(results));
    }

    private record TransactionOutcome(List<StepResult> results, boolean committed) {
    }

    /**
     * 一筆交易內的所有 Step 共用同一個 session。任一 Step 被攔下或失敗，
     * 整筆交易 rollback：這個 Step 之前「本來正常」的 Step 連坐變成
     * ROLLED_BACK，這個 Step 之後「還沒跑到」的 Step 標成 NOT_RUN
     * ——它們真的從未被送到資料庫，跟 ROLLED_BACK（送了又被回復）是兩回事。
     */
    private TransactionOutcome executeTransaction(List<StepDefinition> steps, Map<String, String> parameters) {
        String targetId = steps.get(0).target();
        List<StepResult> committedSoFar = new ArrayList<>();

        try (TargetSession session = sessionFactory.open(targetId, defaults.stepTimeout())) {
            for (int i = 0; i < steps.size(); i++) {
                StepDefinition step = steps.get(i);
                int maxAffectedRows = step.maxAffectedRows() != null ? step.maxAffectedRows() : defaults.maxAffectedRows();
                BoundStatement statement = new BoundStatement(step.sql(), parameters, maxAffectedRows);

                // 兩種「這一步沒過」的原因語意不同，狀態要分開：guard 攔下來是
                // 執行成功、只是列數超標被政策擋下（ROLLED_BACK）；資料庫丟例外
                // 是這一步本身就是壞的那一步（FAILED）。ticket 05 原本就分開，
                // 這裡合併交易的重構不該把這個區分弄丟。
                int affectedRows = 0;
                String failureMessage = null;
                StepStatus triggeringStatus = null;
                try {
                    affectedRows = session.execute(statement);
                    if (AffectedRowsGuard.isAllowed(affectedRows, maxAffectedRows)) {
                        committedSoFar.add(new StepResult(step.id(), StepStatus.COMMITTED, affectedRows, null));
                        continue;
                    }
                    triggeringStatus = StepStatus.ROLLED_BACK;
                    failureMessage = "影響列數 %d 超過上限 %d".formatted(affectedRows, maxAffectedRows);
                } catch (TargetExecutionException e) {
                    triggeringStatus = StepStatus.FAILED;
                    failureMessage = e.getMessage();
                }

                session.rollback();
                List<StepResult> results = new ArrayList<>(cascadeToRolledBack(committedSoFar));
                results.add(new StepResult(step.id(), triggeringStatus, affectedRows, failureMessage));
                for (int j = i + 1; j < steps.size(); j++) {
                    results.add(new StepResult(steps.get(j).id(), StepStatus.NOT_RUN, 0, null));
                }
                return new TransactionOutcome(results, false);
            }

            session.commit();
            return new TransactionOutcome(committedSoFar, true);
        } catch (Exception e) {
            // session 開不起來（例如 Target 連不上）：這筆交易的每個 Step 都算失敗。
            List<StepResult> results = new ArrayList<>();
            for (StepDefinition step : steps) {
                results.add(new StepResult(step.id(), StepStatus.FAILED, 0, e.getMessage()));
            }
            return new TransactionOutcome(results, false);
        }
    }

    private static List<StepResult> cascadeToRolledBack(List<StepResult> committed) {
        return committed.stream()
                .map(r -> new StepResult(r.stepId(), StepStatus.ROLLED_BACK, r.affectedRows(), r.errorMessage()))
                .toList();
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
