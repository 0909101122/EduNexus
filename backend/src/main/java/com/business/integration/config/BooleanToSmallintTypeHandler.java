package com.business.integration.config;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedJdbcTypes;
import org.apache.ibatis.type.MappedTypes;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Boolean 到 SMALLINT 类型处理器
 * 用于将 Java Boolean 类型转换为 PostgreSQL SMALLINT 类型（0/1）
 *
 * @author 业务集成团队
 * @since 2025-11-24
 */
@MappedTypes(Boolean.class)
@MappedJdbcTypes(JdbcType.SMALLINT)
public class BooleanToSmallintTypeHandler extends BaseTypeHandler<Boolean> {

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, Boolean parameter, JdbcType jdbcType) throws SQLException {
        // Boolean -> SMALLINT: true -> 1, false -> 0
        ps.setShort(i, parameter ? (short) 1 : (short) 0);
    }

    @Override
    public Boolean getNullableResult(ResultSet rs, String columnName) throws SQLException {
        // SMALLINT -> Boolean: 1 -> true, 0 -> false, null -> null
        short value = rs.getShort(columnName);
        if (rs.wasNull()) {
            return null;
        }
        return value != 0;
    }

    @Override
    public Boolean getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        // SMALLINT -> Boolean: 1 -> true, 0 -> false, null -> null
        short value = rs.getShort(columnIndex);
        if (rs.wasNull()) {
            return null;
        }
        return value != 0;
    }

    @Override
    public Boolean getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        // SMALLINT -> Boolean: 1 -> true, 0 -> false, null -> null
        short value = cs.getShort(columnIndex);
        if (cs.wasNull()) {
            return null;
        }
        return value != 0;
    }
}

