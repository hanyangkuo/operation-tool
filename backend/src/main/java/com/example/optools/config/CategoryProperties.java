package com.example.optools.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@ConfigurationProperties(prefix = "ops")
public record CategoryProperties(List<Category> categories) {

    public CategoryProperties {
        categories = categories == null ? List.of() : List.copyOf(categories);
    }

    public Set<String> ids() {
        return categories.stream().map(Category::id).collect(Collectors.toUnmodifiableSet());
    }

    public record Category(String id, String label) {
    }
}
