package com.example.optools.web;

import com.example.optools.config.TargetRegistry;
import com.example.optools.task.TaskCatalog;
import com.example.optools.task.TaskDefinition;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskCatalog catalog;
    private final TargetRegistry targetRegistry;

    public TaskController(TaskCatalog catalog, TargetRegistry targetRegistry) {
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

    @GetMapping("/{taskId}")
    public TaskDetail get(@PathVariable String taskId) {
        TaskDefinition task = findTask(taskId);
        return new TaskDetail(
                task.id(),
                task.name(),
                task.description(),
                task.category(),
                task.parameters().stream()
                        .map(p -> new ParameterView(p.name(), p.label(), p.required(), p.pattern(), p.description()))
                        .toList(),
                task.steps().stream()
                        .map(s -> new StepView(s.id(), s.target(), s.sql()))
                        .toList());
    }

    private TaskDefinition findTask(String taskId) {
        return catalog.all().stream()
                .filter(task -> task.id().equals(taskId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found: " + taskId));
    }
}
