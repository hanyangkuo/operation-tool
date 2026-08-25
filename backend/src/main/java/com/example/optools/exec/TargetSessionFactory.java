package com.example.optools.exec;

import java.time.Duration;

public interface TargetSessionFactory {

    TargetSession open(String targetId, Duration statementTimeout);
}
