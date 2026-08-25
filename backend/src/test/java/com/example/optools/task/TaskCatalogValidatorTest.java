package com.example.optools.task;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static com.example.optools.task.TaskCatalogValidator.validate;
import static org.assertj.core.api.Assertions.assertThat;

class TaskCatalogValidatorTest {

    private static final Set<String> TARGET_IDS = Set.of("billing-oracle");
    private static final Set<String> CATEGORY_IDS = Set.of("billing");

    private static TaskDefinition task(String id, String category, List<StepDefinition> steps) {
        return new TaskDefinition(id, id + "-name", "desc", category, steps);
    }

    private static StepDefinition step(String id, String target) {
        return new StepDefinition(id, target, "SELECT 1", null);
    }

    @Test
    void validCatalogHasNoErrors() {
        List<TaskDefinition> tasks = List.of(
                task("t1", "billing", List.of(step("s1", "billing-oracle"))));

        assertThat(validate(tasks, TARGET_IDS, CATEGORY_IDS)).isEmpty();
    }

    @Test
    void duplicateTaskIdIsRejected() {
        List<TaskDefinition> tasks = List.of(
                task("t1", "billing", List.of(step("s1", "billing-oracle"))),
                task("t1", "billing", List.of(step("s2", "billing-oracle"))));

        assertThat(validate(tasks, TARGET_IDS, CATEGORY_IDS))
                .anyMatch(error -> error.contains("t1") && error.contains("重複"));
    }

    @Test
    void duplicateStepIdWithinSameTaskIsRejected() {
        List<TaskDefinition> tasks = List.of(
                task("t1", "billing", List.of(step("s1", "billing-oracle"), step("s1", "billing-oracle"))));

        assertThat(validate(tasks, TARGET_IDS, CATEGORY_IDS))
                .anyMatch(error -> error.contains("t1") && error.contains("s1") && error.contains("Step"));
    }

    @Test
    void unknownCategoryIsRejected() {
        List<TaskDefinition> tasks = List.of(
                task("t1", "does-not-exist", List.of(step("s1", "billing-oracle"))));

        assertThat(validate(tasks, TARGET_IDS, CATEGORY_IDS))
                .anyMatch(error -> error.contains("t1") && error.contains("does-not-exist"));
    }

    @Test
    void unknownTargetIsRejected() {
        List<TaskDefinition> tasks = List.of(
                task("t1", "billing", List.of(step("s1", "does-not-exist"))));

        assertThat(validate(tasks, TARGET_IDS, CATEGORY_IDS))
                .anyMatch(error -> error.contains("s1") && error.contains("does-not-exist"));
    }
}
