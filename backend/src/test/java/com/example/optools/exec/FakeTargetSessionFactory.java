package com.example.optools.exec;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * 記錄呼叫（開了哪些 session、收到哪些綁定後的敘述、最後 commit 還是 rollback）的假實作，
 * 依劇本回傳影響列數或拋出例外。不含任何判斷邏輯——如果這個替身需要知道
 * maxAffectedRows 代表什麼，就代表正式程式碼的職責放錯地方了。
 */
public class FakeTargetSessionFactory implements TargetSessionFactory {

    public record OpenCall(String targetId, Duration statementTimeout) {
    }

    public record ExecuteCall(String targetId, BoundStatement statement) {
    }

    public final List<OpenCall> opens = new ArrayList<>();
    public final List<ExecuteCall> executes = new ArrayList<>();
    public final List<String> committedTargets = new ArrayList<>();
    public final List<String> rolledBackTargets = new ArrayList<>();

    private final Deque<Object> script = new ArrayDeque<>();

    public void willReturnAffectedRows(int rows) {
        script.add(rows);
    }

    public void willThrow(String message) {
        script.add(new TargetExecutionException(message, null));
    }

    public void reset() {
        opens.clear();
        executes.clear();
        committedTargets.clear();
        rolledBackTargets.clear();
        script.clear();
    }

    @Override
    public TargetSession open(String targetId, Duration statementTimeout) {
        opens.add(new OpenCall(targetId, statementTimeout));
        return new FakeTargetSession(targetId);
    }

    private class FakeTargetSession implements TargetSession {
        private final String targetId;

        FakeTargetSession(String targetId) {
            this.targetId = targetId;
        }

        @Override
        public int execute(BoundStatement statement) {
            executes.add(new ExecuteCall(targetId, statement));
            Object next = script.poll();
            if (next instanceof TargetExecutionException exception) {
                throw exception;
            }
            if (next instanceof Integer rows) {
                return rows;
            }
            return 0;
        }

        @Override
        public void commit() {
            committedTargets.add(targetId);
        }

        @Override
        public void rollback() {
            rolledBackTargets.add(targetId);
        }

        @Override
        public void close() {
        }
    }
}
