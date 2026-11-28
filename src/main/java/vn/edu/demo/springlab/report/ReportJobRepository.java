package vn.edu.demo.springlab.report;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

@Repository
public class ReportJobRepository {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public ReportJobRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public void create(String id, String prompt, String templateId) {
        Timestamp now = now();
        jdbcTemplate.update("""
                INSERT INTO report_jobs
                    (id, prompt, template_id, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """, id, prompt, templateId, ReportStatus.QUEUED.name(), now, now);
    }

    public Optional<ReportJob> findById(String id) {
        return jdbcTemplate.query(
                        "SELECT * FROM report_jobs WHERE id = ?",
                        (resultSet, rowNum) -> {
                            String resultJson = resultSet.getString("result_json");
                            JsonNode rows = resultJson == null
                                    ? objectMapper.createArrayNode()
                                    : parseRows(resultJson);
                            return new ReportJob(
                                    resultSet.getString("id"),
                                    resultSet.getString("prompt"),
                                    resultSet.getString("template_id"),
                                    ReportStatus.valueOf(resultSet.getString("status")),
                                    resultSet.getString("generated_sql"),
                                    rows,
                                    resultSet.getString("report_text"),
                                    resultSet.getString("error_message"),
                                    resultSet.getTimestamp("created_at").toLocalDateTime(),
                                    resultSet.getTimestamp("updated_at").toLocalDateTime());
                        },
                        id)
                .stream()
                .findFirst();
    }

    public void markRunning(String id) {
        updateStatus(id, ReportStatus.RUNNING, null);
    }

    public void saveGeneratedSql(String id, String sql) {
        jdbcTemplate.update(
                "UPDATE report_jobs SET generated_sql = ?, updated_at = ? WHERE id = ?",
                sql, now(), id);
    }

    public void complete(String id, String resultJson, String report) {
        jdbcTemplate.update("""
                UPDATE report_jobs
                SET status = ?, result_json = ?, report_text = ?, error_message = NULL, updated_at = ?
                WHERE id = ?
                """, ReportStatus.COMPLETED.name(), resultJson, report, now(), id);
    }

    public void markFailed(String id, String message) {
        updateStatus(id, ReportStatus.FAILED, message);
    }

    private void updateStatus(String id, ReportStatus status, String errorMessage) {
        jdbcTemplate.update("""
                UPDATE report_jobs
                SET status = ?, error_message = ?, updated_at = ?
                WHERE id = ?
                """, status.name(), errorMessage, now(), id);
    }

    private JsonNode parseRows(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Stored report result is not valid JSON", exception);
        }
    }

    private Timestamp now() {
        return Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC));
    }
}
