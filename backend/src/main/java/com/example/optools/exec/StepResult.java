package com.example.optools.exec;

public record StepResult(String stepId, StepStatus status, int affectedRows, String errorMessage) {
}
