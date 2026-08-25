package com.example.optools.web;

import com.example.optools.task.ParameterDefinition;
import com.example.optools.task.TaskDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 前端已經做過一次同樣的檢查（required/pattern），但那只是體驗優化——
 * 有人直接呼叫 API 就繞過去了，所以後端要重驗一次，純函式方便測。
 */
final class ParameterValidation {

    private ParameterValidation() {
    }

    static List<String> validate(TaskDefinition task, Map<String, String> submitted) {
        List<String> errors = new ArrayList<>();
        for (ParameterDefinition parameter : task.parameters()) {
            String value = submitted.get(parameter.name());
            if (parameter.required() && (value == null || value.isBlank())) {
                errors.add("%s 為必填".formatted(parameter.name()));
                continue;
            }
            if (parameter.pattern() != null && value != null && !value.isEmpty() && !value.matches(parameter.pattern())) {
                errors.add("%s 格式不符".formatted(parameter.name()));
            }
        }
        return errors;
    }
}
