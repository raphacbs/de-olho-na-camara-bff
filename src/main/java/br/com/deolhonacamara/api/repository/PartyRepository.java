package br.com.deolhonacamara.api.repository;

import br.com.deolhonacamara.api.model.PartyEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class PartyRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public List<PartyEntity> findAll() {
        String sql = """
            SELECT id, acronym, name, electoral_number, created_at, camara_id, logo_url, uri, in_exercise
            FROM party
            ORDER BY name ASC
        """;

        return jdbcTemplate.query(sql, (rs, i) -> mapRow(rs));
    }

    private PartyEntity mapRow(ResultSet rs) throws SQLException {
        return PartyEntity.builder()
                .id(rs.getInt("id"))
                .acronym(rs.getString("acronym"))
                .name(rs.getString("name"))
                .electoralNumber(rs.getObject("electoral_number") != null ? rs.getInt("electoral_number") : null)
                .camaraId(rs.getObject("camara_id") != null ? rs.getInt("camara_id") : null)
                .logoUrl(rs.getString("logo_url"))
                .uri(rs.getString("uri"))
                .inExercise(rs.getBoolean("in_exercise"))
                .createdAt(rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null)
                .build();
    }

    public void clearInExercise() {
        jdbcTemplate.update("UPDATE party SET in_exercise = false", Map.of());
    }

    public void upsertFromCamara(Integer camaraId,
                                 String acronym,
                                 String name,
                                 String uri,
                                 String logoUrl,
                                 Integer electoralNumber,
                                 boolean inExercise,
                                 boolean keepExistingLogo) {
        Map<String, Object> params = new HashMap<>();
        params.put("camaraId", camaraId);
        params.put("acronym", acronym);
        params.put("name", name);
        params.put("uri", uri);
        params.put("logoUrl", logoUrl);
        params.put("electoralNumber", electoralNumber);
        params.put("inExercise", inExercise);
        params.put("keepExistingLogo", keepExistingLogo);

        int updated = jdbcTemplate.update("""
                UPDATE party SET
                    acronym = :acronym,
                    name = :name,
                    uri = :uri,
                    in_exercise = :inExercise,
                    electoral_number = COALESCE(:electoralNumber, electoral_number),
                    logo_url = CASE WHEN :keepExistingLogo THEN logo_url ELSE :logoUrl END
                WHERE camara_id = :camaraId
                """, params);
        if (updated > 0) {
            return;
        }

        Integer unbound = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM party WHERE acronym = :acronym AND camara_id IS NULL
                """, params, Integer.class);
        if (unbound != null && unbound == 1) {
            jdbcTemplate.update("""
                    UPDATE party SET
                        camara_id = :camaraId,
                        name = :name,
                        uri = :uri,
                        in_exercise = :inExercise,
                        electoral_number = COALESCE(:electoralNumber, electoral_number),
                        logo_url = CASE WHEN :keepExistingLogo THEN logo_url ELSE :logoUrl END
                    WHERE acronym = :acronym AND camara_id IS NULL
                    """, params);
            return;
        }

        jdbcTemplate.update("""
                INSERT INTO party (acronym, name, electoral_number, camara_id, logo_url, uri, in_exercise)
                VALUES (:acronym, :name, :electoralNumber, :camaraId, :logoUrl, :uri, :inExercise)
                """, params);
    }
}
