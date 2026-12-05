package br.com.deolhonacamara.api.repository;

public final class PartyLogoSql {

    private PartyLogoSql() {
    }

    public static String scalar(String alias) {
        return """
                (SELECT pt.logo_url
                 FROM party pt
                 WHERE (
                     %1$s.party_uri ~ '/partidos/[0-9]+$'
                     AND pt.camara_id = (regexp_match(%1$s.party_uri, '/partidos/([0-9]+)$'))[1]::integer
                 ) OR (
                     pt.acronym = %1$s.party
                     AND NOT EXISTS (
                         SELECT 1 FROM party exact
                         WHERE %1$s.party_uri ~ '/partidos/[0-9]+$'
                           AND exact.camara_id = (regexp_match(%1$s.party_uri, '/partidos/([0-9]+)$'))[1]::integer
                     )
                 )
                 ORDER BY
                     CASE
                         WHEN %1$s.party_uri ~ '/partidos/[0-9]+$'
                          AND pt.camara_id = (regexp_match(%1$s.party_uri, '/partidos/([0-9]+)$'))[1]::integer
                         THEN 0 ELSE 1
                     END,
                     pt.in_exercise DESC,
                     pt.camara_id DESC NULLS LAST,
                     pt.id DESC
                 LIMIT 1)
                """.formatted(alias);
    }
}
