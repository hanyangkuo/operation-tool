package com.example.optools.web;

import com.example.optools.config.TargetRegistry;
import com.example.optools.task.TaskCatalog;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskListController {

    private final TaskCatalog catalog;
    private final TargetRegistry targetRegistry;

    public TaskListController(TaskCatalog catalog, TargetRegistry targetRegistry) {
        this.catalog = catalog;
        this.targetRegistry = targetRegistry;
    }

    @GetMapping
    public List<TaskSummary> list() {
        return catalog.all().stream()
                .map(task -> new TaskSummary(
                        task.id(),
                        task.name(),
                        task.description(),
                        task.category(),
                        task.steps().stream().allMatch(step -> targetRegistry.isAvailable(step.target()))))
                .toList();
    }
}
