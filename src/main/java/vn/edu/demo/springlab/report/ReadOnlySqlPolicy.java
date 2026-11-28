package vn.edu.demo.springlab.report;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ReadOnlySqlPolicy {
    private static final Set<String> ALLOWED_TABLES = Set.of(
            "students",
            "suppliers",
            "warehouses",
            "products",
            "inventory",
            "purchase_orders",
            "purchase_order_items");
    private static final Pattern FORBIDDEN = Pattern.compile(
            "\\b(insert|update|delete|merge|drop|alter|create|exec(?:ute)?|truncate|grant|revoke|deny|into|openrowset|opendatasource|bulk|backup|restore|waitfor|use|dbcc)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TABLE_REFERENCE = Pattern.compile(
            "\\b(?:from|join)\\s+((?:\\[[^]]+]|[\\w]+)(?:\\.(?:\\[[^]]+]|[\\w]+)){0,2})",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SELECT_STATEMENT = Pattern.compile("^SELECT\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern COMMA_JOIN = Pattern.compile(
            "\\bfrom\\s+[\\w.\\[\\]]+(?:\\s+(?:as\\s+)?\\w+)?\\s*,",
            Pattern.CASE_INSENSITIVE);

    public String validate(String candidate) {
        if (candidate == null || candidate.isBlank()) {
            throw new IllegalArgumentException("LLM returned an empty SQL query");
        }

        String sql = candidate.strip();
        if (sql.startsWith("```")) {
            sql = sql.replaceFirst("(?i)^```(?:sql)?\\s*", "").replaceFirst("\\s*```$", "").strip();
        }
        sql = sql.replaceFirst(";\\s*$", "").strip();

        if (!SELECT_STATEMENT.matcher(sql).find()) {
            throw new IllegalArgumentException("Only a single SELECT query is permitted");
        }
        if (sql.contains(";") || sql.contains("--") || sql.contains("/*") || sql.contains("*/")
                || sql.contains("#") || FORBIDDEN.matcher(sql).find()
                || COMMA_JOIN.matcher(sql).find()) {
            throw new IllegalArgumentException("The generated SQL contains a prohibited construct");
        }

        Matcher tables = TABLE_REFERENCE.matcher(sql);
        int tableCount = 0;
        while (tables.find()) {
            tableCount++;
            String tableReference = tables.group(1)
                    .replace("[", "")
                    .replace("]", "")
                    .toLowerCase(Locale.ROOT);
            String[] parts = tableReference.split("\\.");
            String tableName = parts[parts.length - 1];
            if ((parts.length > 1 && (parts.length != 2 || !parts[0].equals("dbo")))
                    || !ALLOWED_TABLES.contains(tableName)) {
                throw new IllegalArgumentException("The generated SQL references a table outside the reporting schema");
            }
        }
        if (tableCount == 0) {
            throw new IllegalArgumentException("The generated SQL must query an approved reporting table");
        }
        return sql;
    }
}
