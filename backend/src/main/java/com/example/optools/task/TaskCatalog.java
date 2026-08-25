package com.example.optools.task;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** 所有 Task 定義的單一持有者：只在啟動時載入一次，其他元件都從這裡讀，不重複解析 YAML。 */
@Component
public class TaskCatalog {

    private final List<TaskDefinition> tasks;

    TaskCatalog(TaskLoader loader) {
        this.tasks = loader.loadAll();
    }

    public List<TaskDefinition> all() {
        return tasks;
    }

    public Optional<TaskDefinition> find(String taskId) {
        return tasks.stream().filter(task -> task.id().equals(taskId)).findFirst();
    }
}
