package com.example.optools.task;

import com.example.optools.config.CategoryProperties;
import com.example.optools.config.TargetsProperties;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
class TaskCatalogValidator {

    private final TaskCatalog catalog;
    private final TargetsProperties targets;
    private final CategoryProperties categories;

    TaskCatalogValidator(TaskCatalog catalog, TargetsProperties targets, CategoryProperties categories) {
        this.catalog = catalog;
        this.targets = targets;
        this.categories = categories;
    }

    @PostConstruct
    void validateOnStartup() {
        List<String> errors = validate(catalog.all(), targets.targets().keySet(), categories.ids());
        if (!errors.isEmpty()) {
            throw new TaskConfigurationException(errors);
        }
    }

    /** 純函式：只看資料，不碰 Spring/IO，方便針對每一條規則各自寫測試。 */
    static List<String> validate(List<TaskDefinition> tasks, Set<String> targetIds, Set<String> categoryIds) {
        List<String> errors = new ArrayList<>();
        Set<String> seenTaskIds = new HashSet<>();

        for (TaskDefinition task : tasks) {
            if (!seenTaskIds.add(task.id())) {
                errors.add("Task id 重複: " + task.id());
            }
            if (!categoryIds.contains(task.category())) {
                errors.add("Task '%s' 引用了不存在的 category: %s".formatted(task.id(), task.category()));
            }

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

        return errors;
    }
}
