package com.example.optools.task;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

/** Task 檔一個檔案一個 Task，從 classpath 的 tasks/ 目錄載入，不支援執行期重新載入。 */
@Component
class TaskLoader {

    private static final String LOCATION_PATTERN = "classpath*:tasks/*.yaml";

    private final ResourcePatternResolver resourceResolver;
    private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());

    TaskLoader(ResourcePatternResolver resourceResolver) {
        this.resourceResolver = resourceResolver;
    }

    List<TaskDefinition> loadAll() {
        try {
            Resource[] resources = resourceResolver.getResources(LOCATION_PATTERN);
            List<TaskDefinition> tasks = new ArrayList<>();
            for (Resource resource : resources) {
                try (InputStream in = resource.getInputStream()) {
                    tasks.add(yamlMapper.readValue(in, TaskDefinition.class));
                }
            }
            return List.copyOf(tasks);
        } catch (IOException e) {
            throw new UncheckedIOException("Task 檔載入失敗", e);
        }
    }
}
