package vn.edu.demo.springlab.report;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReadOnlySqlPolicyTest {
    private final ReadOnlySqlPolicy policy = new ReadOnlySqlPolicy();

    @Test
    void shouldAllowReadOnlyQueriesOverApprovedTables() {
        String sql = "SELECT p.sku, i.quantity FROM dbo.inventory i "
                + "JOIN dbo.products p ON p.id = i.product_id";

        assertEquals(sql, policy.validate(sql));
        assertEquals("SELECT * FROM students",
                policy.validate("```sql\nSELECT * FROM students;\n```"));
        assertEquals("SELECT\n* FROM students",
                policy.validate("SELECT\n* FROM students"));
    }

    @Test
    void shouldRejectWritesMultipleStatementsAndUnapprovedTables() {
        assertThrows(IllegalArgumentException.class,
                () -> policy.validate("DELETE FROM students"));
        assertThrows(IllegalArgumentException.class,
                () -> policy.validate("SELECT * FROM students; DELETE FROM students"));
        assertThrows(IllegalArgumentException.class,
                () -> policy.validate("SELECT * FROM sys.tables"));
        assertThrows(IllegalArgumentException.class,
                () -> policy.validate("SELECT * FROM students s, products p"));
        assertThrows(IllegalArgumentException.class,
                () -> policy.validate("SELECT * FROM students -- comment"));
    }
}
