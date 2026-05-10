package hr.fer.helpster.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Map;

@Repository
public class EmailTemplateRepository extends AbstractRepository {

    private static final String GET_TEMPLATE_BY_ID = """
            SELECT et.subject, et.body
            FROM core.email_template et
            WHERE et.id = :id
            """;

    public EmailTemplateRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        super(jdbcTemplate, namedParameterJdbcTemplate);
    }

    public Map<String, String> getTemplateById(long templateId) {
        var params = new MapSqlParameterSource("id", templateId);
        return getNamedParameterJdbcTemplate().queryForObject(GET_TEMPLATE_BY_ID, params,
                (rs, rowNum) -> Map.of(
                        "subject", rs.getString("subject"),
                        "body", rs.getString("body")
                ));
    }
}
