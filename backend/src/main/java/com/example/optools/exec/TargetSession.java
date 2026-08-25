package com.example.optools.exec;

/**
 * 唯一的 JDBC 接縫。實作不做任何判斷——不解讀 maxAffectedRows、不決定
 * commit 或 rollback，只負責照著 BoundStatement 執行並回報影響列數。
 * 所有決策都在 RunExecutor 裡，由 AffectedRowsGuard 這個純函式回答。
 */
public interface TargetSession extends AutoCloseable {

    int execute(BoundStatement statement);

    void commit();

    void rollback();
}
