package br.com.deolhonacamara.api.repository;

import br.com.deolhonacamara.api.model.PageResponse;
import br.com.deolhonacamara.api.model.PoliticianEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class PoliticianRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public void upsertPolitician(PoliticianEntity politician) {
        String sql = """
            INSERT INTO politicians
                (id, name, civil_name, party, party_uri, state, legislature_id, email, uri, photo_url, updated_at)
            VALUES
                (:id, :name, :civilName, :party, :partyUri, :state, :legislatureId, :email, :uri, :photoUrl, CURRENT_TIMESTAMP)
            ON CONFLICT (id) DO UPDATE SET
                name = EXCLUDED.name,
                civil_name = COALESCE(EXCLUDED.civil_name, politicians.civil_name),
                party = EXCLUDED.party,
                party_uri = EXCLUDED.party_uri,
                state = EXCLUDED.state,
                legislature_id = EXCLUDED.legislature_id,
                email = EXCLUDED.email,
                uri = EXCLUDED.uri,
                photo_url = EXCLUDED.photo_url,
                updated_at = CURRENT_TIMESTAMP;
        """;

        Map<String, Object> params = new HashMap<>();
        params.put("id", politician.getId());
        params.put("name", politician.getName());
        params.put("civilName", politician.getCivilName());
        params.put("party", politician.getParty());
        params.put("partyUri", politician.getPartyUri());
        params.put("state", politician.getState());
        params.put("legislatureId", politician.getLegislatureId());
        params.put("email", politician.getEmail());
        params.put("uri", politician.getUri());
        params.put("photoUrl", politician.getPhotoUrl());

        jdbcTemplate.update(sql, params);
    }

    public PageResponse<PoliticianEntity> findAll(Pageable pageable, Map<String, Object> filters) {

        StringBuilder where = new StringBuilder();
        Map<String, Object> params = new HashMap<>();

        // ---- Filtros dinâmicos ----
        if (filters.containsKey("name")) {
            where.append(where.isEmpty() ? " WHERE " : " AND ");
            where.append(" (name ILIKE :name OR civil_name ILIKE :name) ");
            params.put("name", "%" + filters.get("name") + "%");
        }

        if (filters.containsKey("party")) {
            where.append(where.isEmpty() ? " WHERE " : " AND ");
            where.append(" party IN (:party) ");
            params.put("party", filters.get("party"));
        }

        if (filters.containsKey("state")) {
            where.append(where.isEmpty() ? " WHERE " : " AND ");
            where.append(" state IN (:state) ");
            params.put("state", filters.get("state"));
        }

        // ---- SQL de conteúdo ----
        String sql = """
        SELECT id, name, civil_name, party, party_uri, state, legislature_id, email, uri, photo_url, created_at, updated_at
        FROM politicians
    """ + where +
                """
                    ORDER BY name ASC, id ASC
                    LIMIT :limit OFFSET :offset
                """;

        // ---- SQL para contagem ----
        String countSql = "SELECT COUNT(*) FROM politicians " + where;

        // ---- Paginação ----
        params.put("limit", pageable.getPageSize());
        params.put("offset", pageable.getOffset());

        // ---- Execução ----
        List<PoliticianEntity> content =
                jdbcTemplate.query(sql, params, (rs, i) -> mapRow(rs));

        int total = jdbcTemplate.queryForObject(countSql, params, Integer.class);

        return new PageResponse<>(
                content,
                total,
                pageable.getPageNumber(),
                pageable.getPageSize(),
                pageable.getSort()
        );
    }


    public PageResponse<PoliticianEntity> findFollowedByUser(UUID userId, Pageable pageable, Map<String, Object> filters) {
        StringBuilder where = new StringBuilder(" WHERE ufp.user_id = :userId ");
        Map<String, Object> params = new HashMap<>();
        params.put("userId", userId);

        // ---- Filtros dinâmicos ----
        if (filters.containsKey("name")) {
            where.append(" AND (p.name ILIKE :name OR p.civil_name ILIKE :name) ");
            params.put("name", "%" + filters.get("name") + "%");
        }

        if (filters.containsKey("party")) {
            where.append(" AND p.party IN (:party) ");
            params.put("party", filters.get("party"));
        }

        if (filters.containsKey("state")) {
            where.append(" AND p.state IN (:state) ");
            params.put("state", filters.get("state"));
        }

        String sql = """
            SELECT p.id, p.name, p.civil_name, p.party, p.party_uri, p.state, p.legislature_id, p.email, p.uri, p.photo_url,
             p.updated_at, p.created_at
            FROM politicians p
            INNER JOIN user_followed_politicians ufp ON ufp.politician_id = p.id
        """ + where +
                """
                    ORDER BY p.name ASC, p.id ASC
                    LIMIT :limit OFFSET :offset
                """;

        String countSql = """
            SELECT COUNT(*)
            FROM politicians p
            INNER JOIN user_followed_politicians ufp ON ufp.politician_id = p.id
        """ + where;

        params.put("limit", pageable.getPageSize());
        params.put("offset", pageable.getOffset());

        List<PoliticianEntity> content = jdbcTemplate.query(sql, params, (rs, i) -> mapRow(rs));
        int total = Objects.requireNonNull(jdbcTemplate.queryForObject(countSql, params, Integer.class));

        return new PageResponse<>(content, total, pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort());
    }

    public Optional<PoliticianEntity> findById(Integer id) {
        String sql = """
            SELECT id, name, civil_name, party, party_uri, state, legislature_id, email, uri, photo_url, created_at, updated_at
            FROM politicians
            WHERE id = :id
        """;
        var params = Map.of("id", id);
        List<PoliticianEntity> result = jdbcTemplate.query(sql, params, (rs, i) -> mapRow(rs));
        return result.stream().findFirst();
    }

    public void followPolitician(UUID userId, int politicianId) {
        String sql = """
            INSERT INTO user_followed_politicians (user_id, politician_id)
            VALUES (:userId, :politicianId)
            ON CONFLICT DO NOTHING;
        """;
        jdbcTemplate.update(sql, Map.of("userId", userId, "politicianId", politicianId));
    }

    public void unfollowPolitician(UUID userId, int politicianId) {
        String sql = """
            DELETE FROM user_followed_politicians
            WHERE user_id = :userId AND politician_id = :politicianId;
        """;
        jdbcTemplate.update(sql, Map.of("userId", userId, "politicianId", politicianId));
    }

    public Boolean isFollowedByUser(UUID userId, Integer politicianId) {
        String sql = """
            SELECT COUNT(*) > 0 FROM user_followed_politicians
            WHERE user_id = :userId AND politician_id = :politicianId
        """;
        Boolean result = jdbcTemplate.queryForObject(sql,
            Map.of("userId", userId, "politicianId", politicianId),
            Boolean.class);
        return result != null && result;
    }

    /**
     * Returns the politician IDs from the provided list that are followed by the given user.
     *
     * @param userId         user identifier
     * @param politicianIds  politician IDs to check
     * @return set of politician IDs followed by the user
     */
    public Set<Integer> findFollowedPoliticianIds(UUID userId, List<Integer> politicianIds) {
        if (userId == null || politicianIds == null || politicianIds.isEmpty()) {
            return Collections.emptySet();
        }

        String sql = """
            SELECT politician_id
            FROM user_followed_politicians
            WHERE user_id = :userId
              AND politician_id IN (:politicianIds)
        """;

        Map<String, Object> params = new HashMap<>();
        params.put("userId", userId);
        params.put("politicianIds", politicianIds);

        return new HashSet<>(jdbcTemplate.query(sql, params, (rs, i) -> rs.getInt("politician_id")));
    }

    public PageResponse<PoliticianEntity> findAllWithFollowedFilter(UUID userId, Pageable pageable, Map<String, Object> filters) {
        StringBuilder where = new StringBuilder();
        Map<String, Object> params = new HashMap<>();

        Boolean isFollowedFilter = (Boolean) filters.get("isFollowed");

        if (isFollowedFilter != null) {
            if (userId != null) {
                if (isFollowedFilter) {
                    where.append(where.isEmpty() ? " WHERE " : " AND ");
                    where.append(" p.id IN (SELECT politician_id FROM user_followed_politicians WHERE user_id = :userId) ");
                    params.put("userId", userId);
                } else {
                    where.append(where.isEmpty() ? " WHERE " : " AND ");
                    where.append(" p.id NOT IN (SELECT politician_id FROM user_followed_politicians WHERE user_id = :userId) ");
                    params.put("userId", userId);
                }
            } else if (isFollowedFilter) {
                // Se não há usuário autenticado e quer filtrar por isFollowed=true, retorna vazio
                return new PageResponse<>(new ArrayList<>(), 0, pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort());
            }
        }

        // ---- Filtros dinâmicos padrão ----
        if (filters.containsKey("name")) {
            where.append(where.isEmpty() ? " WHERE " : " AND ");
            where.append(" (p.name ILIKE :name OR p.civil_name ILIKE :name) ");
            params.put("name", "%" + filters.get("name") + "%");
        }

        if (filters.containsKey("party")) {
            where.append(where.isEmpty() ? " WHERE " : " AND ");
            where.append(" p.party IN (:party) ");
            params.put("party", filters.get("party"));
        }

        if (filters.containsKey("state")) {
            where.append(where.isEmpty() ? " WHERE " : " AND ");
            where.append(" p.state IN (:state) ");
            params.put("state", filters.get("state"));
        }

        // ---- SQL de conteúdo ----
        String sql = """
        SELECT id, name, civil_name, party, party_uri, state, legislature_id, email, uri, photo_url, created_at, updated_at
        FROM politicians p
    """ + where +
                """
                    ORDER BY name ASC, id ASC
                    LIMIT :limit OFFSET :offset
                """;

        // ---- SQL para contagem ----
        String countSql = "SELECT COUNT(*) FROM politicians p " + where;

        // ---- Paginação ----
        params.put("limit", pageable.getPageSize());
        params.put("offset", pageable.getOffset());

        // ---- Execução ----
        List<PoliticianEntity> content = jdbcTemplate.query(sql, params, (rs, i) -> mapRow(rs));
        int total = jdbcTemplate.queryForObject(countSql, params, Integer.class);

        return new PageResponse<>(content, total, pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort());
    }

    private PoliticianEntity mapRow(ResultSet rs) throws SQLException {
        return PoliticianEntity.builder()
                .id(rs.getInt("id"))
                .name(rs.getString("name"))
                .civilName(rs.getString("civil_name"))
                .party(rs.getString("party"))
                .partyUri(rs.getString("party_uri"))
                .state(rs.getString("state"))
                .legislatureId(rs.getInt("legislature_id"))
                .email(rs.getString("email"))
                .uri(rs.getString("uri"))
                .photoUrl(rs.getString("photo_url"))
                .createdAt(rs.getTimestamp("created_at") != null ? rs.getTimestamp("created_at").toLocalDateTime() : null)
                .updatedAt(rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null)
                .build();
    }
}
