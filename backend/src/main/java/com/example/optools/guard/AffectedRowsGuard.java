package com.example.optools.guard;

/** 純函式：不認識 JDBC，只回答一個問題——這個影響列數放行還是攔截。 */
public final class AffectedRowsGuard {

    private AffectedRowsGuard() {
    }

    public static boolean isAllowed(int affectedRows, int maxAffectedRows) {
        return affectedRows <= maxAffectedRows;
    }
}
