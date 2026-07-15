package com.business.integration.common.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedJdbcTypes;
import org.apache.ibatis.type.MappedTypes;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@MappedTypes(JsonNode.class)
@MappedJdbcTypes(JdbcType.OTHER)
public class JsonNodeTypeHandler extends BaseTypeHandler<JsonNode> {

    private static final Logger LOGGER = LoggerFactory.getLogger(JsonNodeTypeHandler.class);

    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .build();

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, JsonNode parameter, JdbcType jdbcType) throws SQLException {
        try {
            if (parameter == null) {
                ps.setNull(i, Types.OTHER);
            } else {
                String json = parameter.toString();
                LOGGER.debug("JsonNodeTypeHandler.setNonNullParameter index={} json={}", i, json);
                ps.setObject(i, json, Types.OTHER);
            }
        } catch (SQLException e) {
            LOGGER.error("JsonNodeTypeHandler.setNonNullParameter failed", e);
            throw e;
        }
    }

    @Override
    public JsonNode getNullableResult(ResultSet rs, String columnName) throws SQLException {
        String value = rs.getString(columnName);
        LOGGER.debug("JsonNodeTypeHandler.getNullableResult columnName={} raw={}", columnName, value);
        return parse(value);
    }

    @Override
    public JsonNode getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        String value = rs.getString(columnIndex);
        LOGGER.debug("JsonNodeTypeHandler.getNullableResult columnIndex={} raw={}", columnIndex, value);
        return parse(value);
    }

    @Override
    public JsonNode getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        String value = cs.getString(columnIndex);
        LOGGER.debug("JsonNodeTypeHandler.getNullableResult callable columnIndex={} raw={}", columnIndex, value);
        return parse(value);
    }

    private JsonNode parse(String json) throws SQLException {
        if (json == null) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readTree(json);
        } catch (Exception e) {
            throw new SQLException("Failed to parse jsonb content", e);
        }
    }
}

