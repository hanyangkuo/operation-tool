package com.example.optools.task;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 從 SQL Template 文字裡找出 :name 具名佔位符，純字串處理，不管這段 SQL 實際上合不合法。 */
final class SqlPlaceholders {

    private static final Pattern NAMED_PARAMETER = Pattern.compile(":([a-zA-Z_][a-zA-Z0-9_]*)");

    private SqlPlaceholders() {
    }

    static Set<String> namesIn(String sql) {
        Set<String> names = new LinkedHashSet<>();
        Matcher matcher = NAMED_PARAMETER.matcher(sql);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }
}
