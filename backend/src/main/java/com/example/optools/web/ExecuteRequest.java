package com.example.optools.web;

import java.util.Map;

public record ExecuteRequest(Map<String, String> parameters) {

    public ExecuteRequest {
        parameters = parameters == null ? Map.of() : Map.copyOf(parameters);
    }
}
