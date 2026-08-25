package com.example.optools.web;

import java.util.List;

public record TaskDetail(
        String id,
        String name,
        String description,
        String category,
        List<ParameterView> parameters,
        List<StepView> steps
) {
}
