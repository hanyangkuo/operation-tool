package com.example.optools.task;

import java.util.List;

public record TaskDefinition(String id, String name, String description, String category, List<StepDefinition> steps) {

    public TaskDefinition {
        steps = steps == null ? List.of() : List.copyOf(steps);
    }
}
