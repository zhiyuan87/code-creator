package com.code.creator.dao.impl;

import com.code.creator.dao.DatabaseDao;
import com.code.creator.mapper.PostgresDatabaseMapper;
import com.code.creator.model.dto.ColumnDTO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * PostgreSQL 数据库 DAO 实现类
 *
 * @author zhiyuan
 * @since 2026-05-29 17:56:42
 */
@Slf4j
@Repository
@ConditionalOnProperty(name = "spring.datasource.driver-class-name", havingValue = "org.postgresql.Driver")
public class PostgresDatabaseDaoImpl extends DatabaseDao {

    @Resource
    private PostgresDatabaseMapper postgresDatabaseMapper;

    @Override
    public String findTableComment(String table) {
        return postgresDatabaseMapper.findTableComment(table);
    }

    @Override
    protected List<Map<String, Object>> queryRawColumns(String table) {
        return postgresDatabaseMapper.findTableColumns(table);
    }

    @Override
    protected ColumnDTO convertMapToColumnDTO(Map<String, Object> resultMap) {
        var columnDTO = new ColumnDTO();
        columnDTO.setColumnName(getString(resultMap, "column_name"));
        columnDTO.setDataType(convertDataType(
                getString(resultMap, "data_type"),
                getString(resultMap, "udt_name")
        ));
        columnDTO.setColumnComment(getString(resultMap, "column_comment"));
        columnDTO.setNullable("YES".equalsIgnoreCase(getString(resultMap, "is_nullable")));
        columnDTO.setColumnDefault(getString(resultMap, "column_default"));
        return columnDTO;
    }

    /**
     * PostgreSQL 在 information_schema.columns 中统一使用 ARRAY 表示数组，
     * 具体元素类型由 udt_name 标识。
     */
    private String convertDataType(String dataType, String udtName) {
        if ("ARRAY".equalsIgnoreCase(dataType)) {
            return switch (udtName == null ? "" : udtName.toLowerCase()) {
                case "_int4" -> "INTEGER[]";
                case "_int8" -> "BIGINT[]";
                case "_numeric" -> "DECIMAL[]";
                case "_varchar" -> "VARCHAR[]";
                default -> "VARCHAR";
            };
        }

        return convertDataType(dataType);
    }

    @Override
    protected String convertDataType(String dataType) {
        if (dataType == null || dataType.isEmpty()) {
            return "VARCHAR";
        }

        return switch (dataType.toLowerCase()) {
            case "bigint", "bigserial" -> "BIGINT";
            case "bigint[]" -> "BIGINT[]";
            case "integer", "int", "serial" -> "INTEGER";
            case "integer[]", "int[]" -> "INTEGER[]";
            case "smallint", "smallserial" -> "SMALLINT";
            case "boolean" -> "BOOLEAN";
            case "character varying", "varchar" -> "VARCHAR";
            case "character varying[]", "varchar[]" -> "VARCHAR[]";
            case "character", "char" -> "CHAR";
            case "text" -> "TEXT";
            case "timestamp without time zone", "timestamp" -> "TIMESTAMP";
            case "timestamp with time zone", "timestamptz" -> "TIMESTAMP";
            case "date" -> "DATE";
            case "time without time zone", "time" -> "TIME";
            case "numeric", "decimal" -> "DECIMAL";
            case "numeric[]", "decimal[]" -> "DECIMAL[]";
            case "real", "float4" -> "FLOAT";
            case "double precision", "float8" -> "DOUBLE";
            case "bytea" -> "BLOB";
            case "json", "jsonb" -> "JSON";
            case "uuid" -> "VARCHAR";
            default -> "VARCHAR";
        };
    }
}
