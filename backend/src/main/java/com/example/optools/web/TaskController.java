package com.example.optools.web;

import com.example.optools.config.TargetRegistry;
import com.example.optools.exec.RunExecutor;
import com.example.optools.exec.RunResult;
import com.example.optools.task.TaskCatalog;
import com.example.optools.task.TaskDefinition;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskCatalog catalog;
    private final TargetRegistry targetRegistry;
    private final RunExecutor runExecutor;

    public TaskController(TaskCatalog catalog, TargetRegistry targetRegistry, RunExecutor runExecutor) {
        this.catalog = catalog;
        this.targetRegistry = targetRegistry;
        this.runExecutor = runExecutor;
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

    @PostMapping("/{taskId}/run")
    public ResponseEntity<?> run(@PathVariable String taskId, @RequestBody ExecuteRequest request,
                                  @AuthenticationPrincipal OidcUser principal) {
        TaskDefinition task = findTask(taskId);

        List<String> validationErrors = ParameterValidation.validate(task, request.parameters());
        if (!validationErrors.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("errors", validationErrors));
        }

        RunResult result = runExecutor.execute(task, request.parameters(), principal.getPreferredUsername());
        return ResponseEntity.ok(result);
    }

    private TaskDefinition findTask(String taskId) {
        return catalog.find(taskId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Task not found: " + taskId));
    }
}
