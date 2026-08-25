package com.example.optools.task;

import java.util.List;

public class TaskConfigurationException extends RuntimeException {

    public TaskConfigurationException(List<String> errors) {
        super("Task 設定有誤，拒絕啟動：\n - " + String.join("\n - ", errors));
    }
}
