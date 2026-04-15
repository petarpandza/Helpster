package hr.fer.helpster.models.mapper;

import org.springframework.jdbc.core.RowMapper;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

public interface MyRowMapper<T> extends RowMapper<T> {
    default OffsetDateTime toDateTime(ResultSet rs, String columnName) throws SQLException {
        Timestamp ts = rs.getTimestamp(columnName);
        if (ts == null) {
            return null;
        }
        return ts.toInstant().atOffset(ZoneOffset.UTC);
    }

    default List<Long> toLongList(ResultSet rs, String columnName) throws SQLException {
        Array arrObj = rs.getArray(columnName);
        if (arrObj == null) {
            return List.of();
        }
        Long[] arrLong = (Long[]) arrObj.getArray();
        return new ArrayList<>(List.of(arrLong));
    }
}
