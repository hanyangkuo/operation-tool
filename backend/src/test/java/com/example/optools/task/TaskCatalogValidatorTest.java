package com.example.optools.task;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import static com.example.optools.task.TaskCatalogValidator.validate;
import static com.example.optools.task.TaskCatalogValidator.warnings;
import static org.assertj.core.api.Assertions.assertThat;

class TaskCatalogValidatorTest {

    private static final Set<String> TARGET_IDS = Set.of("billing-oracle");
    private static final Set<String> CATEGORY_IDS = Set.of("billing");
    private static final Duration HARD_LIMIT = Duration.ofSeconds(120);

    private static TaskDefinition task(String id, String category, List<ParameterDefinition> parameters,
                                        List<StepDefinition> steps) {
        return new TaskDefinition(id, id + "-name", "desc", category, parameters, steps, null);
    }

    private static TaskDefinition task(String id, String category, List<StepDefinition> steps) {
        return task(id, category, List.of(), steps);
    }

    private static StepDefinition step(String id, String target) {
        return step(id, target, "SELECT 1");
    }

    private static StepDefinition step(String id, String target, String sql) {
        return new StepDefinition(id, target, sql, null);
    }

    private static List<String> validateWithDefaults(List<TaskDefinition> tasks) {
        return validate(tasks, TARGET_IDS, CATEGORY_IDS, HARD_LIMIT);
    }

    @Test
    void validCatalogHasNoErrors() {
        List<TaskDefinition> tasks = List.of(task("t1", "billing", List.of(step("s1", "billing-oracle"))));

        assertThat(validateWithDefaults(tasks)).isEmpty();
    }

    @Test
    void duplicateTaskIdIsRejected() {
        List<TaskDefinition> tasks = List.of(
                task("t1", "billing", List.of(step("s1", "billing-oracle"))),
                task("t1", "billing", List.of(step("s2", "billing-oracle"))));

        assertThat(validateWithDefaults(tasks)).anyMatch(error -> error.contains("t1") && error.contains("重複"));
    }

    @Test
    void duplicateStepIdWithinSameTaskIsRejected() {
        List<TaskDefinition> tasks = List.of(
                task("t1", "billing", List.of(step("s1", "billing-oracle"), step("s1", "billing-oracle"))));

        assertThat(validateWithDefaults(tasks)).anyMatch(error -> error.contains("t1") && error.contains("s1") && error.contains("Step"));
    }

    @Test
    void unknownCategoryIsRejected() {
        List<TaskDefinition> tasks = List.of(task("t1", "does-not-exist", List.of(step("s1", "billing-oracle"))));

        assertThat(validateWithDefaults(tasks)).anyMatch(error -> error.contains("t1") && error.contains("does-not-exist"));
    }

    @Test
    void unknownTargetIsRejected() {
        List<TaskDefinition> tasks = List.of(task("t1", "billing", List.of(step("s1", "does-not-exist"))));

        assertThat(validateWithDefaults(tasks)).anyMatch(error -> error.contains("s1") && error.contains("does-not-exist"));
    }

    @Test
    void parameterNameCollidingWithBuiltInIsRejected() {
        ParameterDefinition badParam = new ParameterDefinition("operator", "label", true, null, "desc");
        List<TaskDefinition> tasks = List.of(
                task("t1", "billing", List.of(badParam), List.of(step("s1", "billing-oracle", "SELECT :operator"))));

        assertThat(validateWithDefaults(tasks)).anyMatch(error -> error.contains("operator") && error.contains("Built-in"));
    }

    @Test
    void declaredParameterNotUsedInAnySqlIsRejected() {
        ParameterDefinition unused = new ParameterDefinition("userId", "label", true, null, "desc");
        List<TaskDefinition> tasks = List.of(
                task("t1", "billing", List.of(unused), List.of(step("s1", "billing-oracle", "SELECT 1"))));

        assertThat(validateWithDefaults(tasks)).anyMatch(error -> error.contains("userId") && error.contains("沒有任何 SQL"));
    }

    @Test
    void sqlPlaceholderWithoutDeclaredParameterIsRejected() {
        List<TaskDefinition> tasks = List.of(
                task("t1", "billing", List.of(), List.of(step("s1", "billing-oracle", "SELECT :userId"))));

        assertThat(validateWithDefaults(tasks)).anyMatch(error -> error.contains("userId") && error.contains("未宣告"));
    }

    @Test
    void builtInPlaceholdersDoNotNeedDeclaration() {
        List<TaskDefinition> tasks = List.of(
                task("t1", "billing", List.of(),
                        List.of(step("s1", "billing-oracle", "INSERT INTO t VALUES (:operator, :runId, :now)"))));

        assertThat(validateWithDefaults(tasks)).isEmpty();
    }

    @Test
    void runTimeoutOverrideWithinHardLimitIsAccepted() {
        TaskDefinition task = new TaskDefinition("t1", "name", "desc", "billing", List.of(),
                List.of(step("s1", "billing-oracle")), "60s");

        assertThat(validateWithDefaults(List.of(task))).isEmpty();
    }

    @Test
    void runTimeoutOverrideExceedingHardLimitIsRejected() {
        TaskDefinition task = new TaskDefinition("t1", "name", "desc", "billing", List.of(),
                List.of(step("s1", "billing-oracle")), "121s");

        assertThat(validateWithDefaults(List.of(task))).anyMatch(error -> error.contains("t1") && error.contains("硬上限"));
    }

    @Test
    void nonContiguousSameTargetStepsProduceAWarningNotAnError() {
        // A, B, A：跟 TransactionPlannerTest 驗證的同一個排列，這裡驗證的是
        // 「這個排列該不該讓啟動失敗」——不該，只是提醒。target 都用真的存在的，
        // 避免同時觸發「target 不存在」的錯誤，干擾這個測試只想看的東西。
        TaskDefinition task = new TaskDefinition("t1", "name", "desc", "billing", List.of(),
                List.of(new StepDefinition("s1", "billing-oracle", "SELECT 1", null),
                        new StepDefinition("s2", "member-mysql", "SELECT 1", null),
                        new StepDefinition("s3", "billing-oracle", "SELECT 1", null)),
                null);

        assertThat(validate(List.of(task), Set.of("billing-oracle", "member-mysql"), CATEGORY_IDS, HARD_LIMIT))
                .isEmpty();
        assertThat(warnings(List.of(task)))
                .anyMatch(warning -> warning.contains("t1") && warning.contains("billing-oracle"));
    }

    @Test
    void contiguousSameTargetStepsProduceNoWarning() {
        List<TaskDefinition> tasks = List.of(
                task("t1", "billing", List.of(step("s1", "billing-oracle"), step("s2", "billing-oracle"))));

        assertThat(warnings(tasks)).isEmpty();
    }
}
