package com.example.optools.plan;

import com.example.optools.task.StepDefinition;

import java.util.ArrayList;
import java.util.List;

/**
 * 純函式：輸入有序的 Step 序列，輸出交易分組。同一 Target 上連續的 Step
 * 合併為單一交易，換 Target 就切開。同 Target 但不連續的排列（A,B,A）
 * 產生三筆獨立交易，不會被誤合併——因為第一筆交易在遇到 B 的當下就已經
 * 切開了，後面重新出現的 A 沒有辦法回頭併回去。
 */
public final class TransactionPlanner {

    private TransactionPlanner() {
    }

    public static List<List<StepDefinition>> plan(List<StepDefinition> steps) {
        List<List<StepDefinition>> transactions = new ArrayList<>();
        List<StepDefinition> current = null;
        String currentTarget = null;

        for (StepDefinition step : steps) {
            if (current != null && step.target().equals(currentTarget)) {
                current.add(step);
            } else {
                current = new ArrayList<>();
                current.add(step);
                transactions.add(current);
                currentTarget = step.target();
            }
        }

        return transactions;
    }
}
