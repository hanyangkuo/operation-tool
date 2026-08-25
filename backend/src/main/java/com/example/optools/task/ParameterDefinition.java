package com.example.optools.task;

public record ParameterDefinition(String name, String label, boolean required, String pattern, String description) {
}
