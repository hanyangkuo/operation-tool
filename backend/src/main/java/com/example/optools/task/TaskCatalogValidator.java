package com.example.optools.task;

import com.example.optools.config.CategoryProperties;
import com.example.optools.config.RunDefaultsProperties;
import com.example.optools.config.TargetsProperties;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.convert.DurationStyle;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
class TaskCatalogValidator {

    private final TaskCatalog catalog;
    private final TargetsProperties targets;
    private final CategoryProperties categories;
    private final RunDefaultsProperties runDefaults;

    TaskCatalogValidator(TaskCatalog catalog, TargetsProperties targets, CategoryProperties categories,
                          RunDefaultsProperties runDefaults) {
        this.catalog = catalog;
        this.targets = targets;
        this.categories = categories;
        this.runDefaults = runDefaults;
    }

    @PostConstruct
    void validateOnStartup() {
        List<String> errors = validate(catalog.all(), targets.targets().keySet(), categories.ids(),
                runDefaults.runTimeoutHardLimit());
        if (!errors.isEmpty()) {
            throw new TaskConfigurationException(errors);
        }
    }

    /** 純函式：只看資料，不碰 Spring/IO，方便針對每一條規則各自寫測試。 */
    static List<String> validate(List<TaskDefinition> tasks, Set<String> targetIds, Set<String> categoryIds,
                                  Duration runTimeoutHardLimit) {
        List<String> errors = new ArrayList<>();
        Set<String> seenTaskIds = new HashSet<>();

        for (TaskDefinition task : tasks) {
            if (!seenTaskIds.add(task.id())) {
                errors.add("Task id 重複: " + task.id());
            }
            if (!categoryIds.contains(task.category())) {
                errors.add("Task '%s' 引用了不存在的 category: %s".formatted(task.id(), task.category()));
            }

            validateSteps(task, targetIds, errors);
            validateParameters(task, errors);

            if (task.runTimeout() != null) {
                Duration override = DurationStyle.detectAndParse(task.runTimeout());
                if (override.compareTo(runTimeoutHardLimit) > 0) {
                    errors.add("Task '%s' 覆寫的 timeout (%s) 超過硬上限 (%s)"
                            .formatted(task.id(), task.runTimeout(), runTimeoutHardLimit));
                }
            }
        }

        return errors;
    }

    private static void validateSteps(TaskDefinition task, Set<String> targetIds, List<String> errors) {
        Set<String> seenStepIds = new HashSet<>();
        for (StepDefinition step : task.steps()) {
            if (!seenStepIds.add(step.id())) {
                errors.add("Task '%s' 內有重複的 Step id: %s".formatted(task.id(), step.id()));
            }
            if (!targetIds.contains(step.target())) {
                errors.add("Task '%s' 的 Step '%s' 引用了不存在的 target: %s".formatted(task.id(), step.id(), step.target()));
            }
        }
    }

    private static void validateParameters(TaskDefinition task, List<String> errors) {
        Set<String> declared = task.parameters().stream()
                .map(ParameterDefinition::name)
                .collect(Collectors.toUnmodifiableSet());

        for (ParameterDefinition parameter : task.parameters()) {
            if (BuiltInParameters.NAMES.contains(parameter.name())) {
                errors.add("Task '%s' 的 Parameter '%s' 與 Built-in Parameter 名稱衝突"
                        .formatted(task.id(), parameter.name()));
            }
        }

        Set<String> usedInSql = task.steps().stream()
                .flatMap(step -> SqlPlaceholders.namesIn(step.sql()).stream())
                .collect(Collectors.toUnmodifiableSet());

        for (String name : declared) {
            if (!usedInSql.contains(name)) {
                errors.add("Task '%s' 宣告了 Parameter '%s'，但沒有任何 SQL Template 用到它".formatted(task.id(), name));
            }
        }
        for (String name : usedInSql) {
            if (!declared.contains(name) && !BuiltInParameters.NAMES.contains(name)) {
                errors.add("Task '%s' 的 SQL Template 用到未宣告的 Parameter: %s".formatted(task.id(), name));
            }
        }
    }
}
