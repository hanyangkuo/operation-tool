package com.example.optools.exec;

import java.util.List;

public record RunResult(String runId, RunStatus status, List<StepResult> steps) {
}
