package com.example.optools.task;

public record StepDefinition(String id, String target, String sql, Integer maxAffectedRows) {
}
