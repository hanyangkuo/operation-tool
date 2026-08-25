package com.example.optools.exec;

import java.util.Map;

public record BoundStatement(String sql, Map<String, String> parameters, int maxAffectedRows) {
}
