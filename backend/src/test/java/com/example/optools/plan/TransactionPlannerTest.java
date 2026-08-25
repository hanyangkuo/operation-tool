package com.example.optools.plan;

import com.example.optools.task.StepDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.example.optools.plan.TransactionPlanner.plan;
import static org.assertj.core.api.Assertions.assertThat;

class TransactionPlannerTest {

    private static StepDefinition step(String id, String target) {
        return new StepDefinition(id, target, "SELECT 1", null);
    }

    @Test
    void singleStepIsItsOwnTransaction() {
        List<StepDefinition> steps = List.of(step("s1", "A"));

        assertThat(plan(steps)).containsExactly(List.of(step("s1", "A")));
    }

    @Test
    void consecutiveStepsOnSameTargetMergeIntoOneTransaction() {
        List<StepDefinition> steps = List.of(step("s1", "A"), step("s2", "A"));

        assertThat(plan(steps)).containsExactly(List.of(step("s1", "A"), step("s2", "A")));
    }

    @Test
    void changingTargetStartsANewTransaction() {
        List<StepDefinition> steps = List.of(step("s1", "A"), step("s2", "B"));

        assertThat(plan(steps)).containsExactly(List.of(step("s1", "A")), List.of(step("s2", "B")));
    }

    @Test
    void nonConsecutiveSameTargetProducesSeparateTransactions() {
        // S1->A, S2->A, S3->B, S4->A：照 spec 的例子，切成 {S1,S2} / {S3} / {S4} 三筆。
        List<StepDefinition> steps = List.of(
                step("s1", "A"), step("s2", "A"), step("s3", "B"), step("s4", "A"));

        assertThat(plan(steps)).containsExactly(
                List.of(step("s1", "A"), step("s2", "A")),
                List.of(step("s3", "B")),
                List.of(step("s4", "A")));
    }

    @Test
    void abaPatternNeverMergesTheTwoAOccurrences() {
        List<StepDefinition> steps = List.of(step("s1", "A"), step("s2", "B"), step("s3", "A"));

        List<List<StepDefinition>> result = plan(steps);

        assertThat(result).hasSize(3);
        assertThat(result.get(0)).containsExactly(step("s1", "A"));
        assertThat(result.get(2)).containsExactly(step("s3", "A"));
        // 兩個 A 分屬不同交易物件，不是同一組被誤合併。
        assertThat(result.get(0)).isNotSameAs(result.get(2));
    }

    @Test
    void emptyStepListProducesNoTransactions() {
        assertThat(plan(List.of())).isEmpty();
    }
}
