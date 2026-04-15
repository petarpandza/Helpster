package hr.fer.helpster.repository;

import hr.fer.helpster.models.ArticleRequest;
import hr.fer.helpster.models.ArticleResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

@Repository
public class ArticleRepository extends AbstractRepository {

    private static final String GET_ARTICLES_FOR_TICKET = """
            SELECT
                a.id              AS id,
                a.title           AS title,
                a.description     AS description,
                a.ticket_id       AS ticket_id,
                a.article_type_id AS article_type_id,
                at.name           AS article_type_name,
                a.creator_id      AS creator_id,
                u.username        AS creator_username,
                a.created_at      AS created_at,
                a.modified_at     AS modified_at
            FROM core.article a
            JOIN core.article_type at ON at.id = a.article_type_id
            LEFT JOIN core."user" u ON u.id = a.creator_id
            WHERE a.ticket_id = :ticket_id
            ORDER BY a.id
            """;

    private static final String INSERT_ARTICLE = """
            INSERT INTO core.article(title, description, ticket_id, article_type_id, creator_id)
            VALUES (:title, :description, :ticket_id, :article_type_id, :creator_id)
            RETURNING id
            """;

    private static final String UPDATE_ARTICLE = """
            UPDATE core.article
            SET title = :title,
                description = :description,
                article_type_id = :article_type_id,
                modified_at = NOW()
            WHERE id = :id
            """;

    private static final String DELETE_ARTICLE = """
            DELETE FROM core.article
            WHERE id = :id
            """;

    private static final String GET_ARTICLE_BY_ID = """
            SELECT
                a.id              AS id,
                a.title           AS title,
                a.description     AS description,
                a.ticket_id       AS ticket_id,
                a.article_type_id AS article_type_id,
                at.name           AS article_type_name,
                a.creator_id      AS creator_id,
                u.username        AS creator_username,
                a.created_at      AS created_at,
                a.modified_at     AS modified_at
            FROM core.article a
            JOIN core.article_type at ON at.id = a.article_type_id
            LEFT JOIN core."user" u ON u.id = a.creator_id
            WHERE a.id = :id
            """;

    public ArticleRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        super(jdbcTemplate, namedParameterJdbcTemplate);
    }

    public List<ArticleResponse> getArticlesForTicket(long ticketId) {
        var params = new MapSqlParameterSource("ticket_id", ticketId);
        return getNamedParameterJdbcTemplate().query(GET_ARTICLES_FOR_TICKET, params, (rs, _rowNum) -> mapRow(rs));
    }

    public ArticleResponse getArticleById(long id) {
        var params = new MapSqlParameterSource("id", id);
        return getNamedParameterJdbcTemplate().queryForObject(GET_ARTICLE_BY_ID, params, (rs, _rowNum) -> mapRow(rs));
    }

    public long insertArticle(ArticleRequest request, long creatorId) {
        var params = new MapSqlParameterSource()
                .addValue("title", request.getTitle())
                .addValue("description", request.getDescription())
                .addValue("ticket_id", request.getTicketId())
                .addValue("article_type_id", request.getArticleTypeId())
                .addValue("creator_id", creatorId);
        Long id = getNamedParameterJdbcTemplate().queryForObject(INSERT_ARTICLE, params, Long.class);
        return Objects.requireNonNull(id);
    }

    public int updateArticle(long id, ArticleRequest request) {
        var params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("title", request.getTitle())
                .addValue("description", request.getDescription())
                .addValue("article_type_id", request.getArticleTypeId());
        return getNamedParameterJdbcTemplate().update(UPDATE_ARTICLE, params);
    }

    public int deleteArticle(long id) {
        return getNamedParameterJdbcTemplate().update(DELETE_ARTICLE, new MapSqlParameterSource("id", id));
    }

    private ArticleResponse mapRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new ArticleResponse()
                .id(rs.getLong("id"))
                .title(rs.getString("title"))
                .description(rs.getString("description"))
                .ticketId(rs.getLong("ticket_id"))
                .articleTypeId(rs.getLong("article_type_id"))
                .articleTypeName(rs.getString("article_type_name"))
                .creatorId(rs.getLong("creator_id"))
                .creatorUsername(rs.getString("creator_username"))
                .createdAt(toOffsetDateTime(rs.getTimestamp("created_at")))
                .modifiedAt(toOffsetDateTime(rs.getTimestamp("modified_at")));
    }

    private OffsetDateTime toOffsetDateTime(Timestamp ts) {
        return ts != null ? ts.toInstant().atOffset(ZoneOffset.UTC) : null;
    }
}
