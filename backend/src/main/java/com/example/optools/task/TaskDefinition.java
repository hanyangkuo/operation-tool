package com.example.optools.task;

import java.util.List;

public record TaskDefinition(
        String id,
        String name,
        String description,
        String category,
        List<ParameterDefinition> parameters,
        List<StepDefinition> steps,
        String runTimeout
) {

    public TaskDefinition {
        parameters = parameters == null ? List.of() : List.copyOf(parameters);
        steps = steps == null ? List.of() : List.copyOf(steps);
    }
}
