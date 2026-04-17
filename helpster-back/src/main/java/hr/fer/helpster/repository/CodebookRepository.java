package hr.fer.helpster.repository;

import hr.fer.helpster.models.ArticleTypeResponse;
import hr.fer.helpster.models.TicketStatusResponse;
import hr.fer.helpster.models.UserFunctionResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class CodebookRepository extends AbstractRepository {

    private static final String GET_TICKET_STATUSES = """
            SELECT id, name, icon
            FROM core.ticket_status
            ORDER BY id
            """;

    private static final String GET_ARTICLE_TYPES = """
            SELECT id, name
            FROM core.article_type
            ORDER BY id
            """;

    private static final String GET_USER_FUNCTIONS = """
            SELECT id, name, description
            FROM core.user_function
            ORDER BY id
            """;

    public CodebookRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        super(jdbcTemplate, namedParameterJdbcTemplate);
    }

    public List<TicketStatusResponse> getTicketStatuses() {
        return getJdbcTemplate().query(
                GET_TICKET_STATUSES,
                (rs, _rowNum) -> new TicketStatusResponse()
                        .id(rs.getLong("id"))
                        .name(rs.getString("name"))
                        .icon(rs.getString("icon")));
    }

    public List<ArticleTypeResponse> getArticleTypes() {
        return getJdbcTemplate().query(
                GET_ARTICLE_TYPES,
                (rs, _rowNum) -> new ArticleTypeResponse()
                        .id(rs.getLong("id"))
                        .name(rs.getString("name")));
    }

    public List<UserFunctionResponse> getUserFunctions() {
        return getJdbcTemplate().query(
                GET_USER_FUNCTIONS,
                (rs, _rowNum) -> new UserFunctionResponse()
                        .id(rs.getLong("id"))
                        .name(rs.getString("name"))
                        .description(rs.getString("description")));
    }
}
