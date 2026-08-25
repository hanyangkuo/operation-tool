package com.example.optools.task;

import java.util.Set;

/** 不需宣告、Admin 無法提供或覆寫：執行者、Run 識別碼、應用伺服器時間。實際綁定值留到 05。 */
public final class BuiltInParameters {

    public static final String OPERATOR = "operator";
    public static final String RUN_ID = "runId";
    public static final String NOW = "now";

    public static final Set<String> NAMES = Set.of(OPERATOR, RUN_ID, NOW);

    private BuiltInParameters() {
    }
}
