package tn.rafiqcare.api.organisation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Repository
public class OrganisationRepository {

    private static final String SELECT = """
            SELECT o.org_id, o.org_name, o.service_type, o.governorate, o.contact_phone, o.address, o.cost,
                   o.verified_date, o.verification_method,
                   COALESCE(string_agg(ol.language, ',' ORDER BY ol.language), '') AS languages
            FROM organisations o
            LEFT JOIN organisation_languages ol ON ol.org_id = o.org_id
            """;

    private static final RowMapper<OrganisationView> MAPPER = (rs, i) -> {
        String langs = rs.getString("languages");
        return new OrganisationView(
                rs.getString("org_id"),
                rs.getString("org_name"),
                rs.getString("service_type"),
                rs.getString("governorate").trim(),
                rs.getString("contact_phone"),
                rs.getString("address"),
                rs.getString("cost"),
                rs.getObject("verified_date", LocalDate.class),
                rs.getString("verification_method"),
                langs.isEmpty() ? List.of() : Arrays.asList(langs.split(",")));
    };

    private final JdbcTemplate jdbc;

    public OrganisationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Recherche par gouvernorat et/ou type de service (les deux sont facultatifs). */
    public List<OrganisationView> search(String governorate, String serviceType) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if (governorate != null) {
            sql.append(" AND o.governorate = ?");
            args.add(governorate);
        }
        if (serviceType != null) {
            sql.append(" AND o.service_type = ?");
            args.add(serviceType);
        }
        sql.append(" GROUP BY o.org_id ORDER BY o.org_name");
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    public Optional<OrganisationView> findById(String orgId) {
        return jdbc.query(SELECT + " WHERE o.org_id = ? GROUP BY o.org_id", MAPPER, orgId).stream().findFirst();
    }
}
