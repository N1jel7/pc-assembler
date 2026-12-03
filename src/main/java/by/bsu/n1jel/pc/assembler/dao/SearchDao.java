package by.bsu.n1jel.pc.assembler.dao;

import by.bsu.n1jel.pc.assembler.dto.request.search.*;
import by.bsu.n1jel.pc.assembler.entity.*;
import by.bsu.n1jel.pc.assembler.entity.enums.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.util.*;

@Repository
public class SearchDao {
    @PersistenceContext private EntityManager entityManager;
    private static final String COST = "coalesce((select sum(bp.quantity * bp.component.price) from BuildPartition bp where bp.build = e), 0)";

    /** Each word must match; %, _ and ! are treated literally, never as user wildcards. */
    private void words(StringBuilder hql, Map<String, Object> params, String input, String... expressions) {
        if (input == null || input.isBlank()) return;
        String trimmed = input.trim().toLowerCase(Locale.ROOT);
        if (trimmed.length() > 200) trimmed = trimmed.substring(0, 200);
        String[] tokens = trimmed.split("\\s+");
        for (int i = 0; i < Math.min(tokens.length, 10); i++) {
            String key = "word" + i;
            String pattern = "%" + tokens[i].replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
            params.put(key, pattern);
            hql.append(" and (");
            for (int j = 0; j < expressions.length; j++) {
                if (j > 0) hql.append(" or ");
                hql.append(expressions[j].replace("?", ":" + key));
            }
            hql.append(")");
        }
    }

    private String like(String expression) { return "lower(" + expression + ") like ? escape '!'"; }
    private boolean badPrices(BigDecimal from, BigDecimal to) {
        return (from != null && from.signum() < 0) || (to != null && to.signum() < 0)
                || (from != null && to != null && from.compareTo(to) > 0);
    }

    private void prices(StringBuilder hql, Map<String, Object> params, String expression, BigDecimal from, BigDecimal to) {
        if (from != null) { hql.append(" and ").append(expression).append(" >= :priceFrom"); params.put("priceFrom", from); }
        if (to != null) { hql.append(" and ").append(expression).append(" <= :priceTo"); params.put("priceTo", to); }
    }

    private <T> Page<T> page(Class<T> type, String from, String order, Map<String, Object> params, Pageable requested) {
        var countQuery = entityManager.createQuery("select count(*) " + from, Long.class);
        params.forEach(countQuery::setParameter);
        long count = countQuery.getSingleResult();
        int last = count == 0 ? 0 : (int) Math.min(Integer.MAX_VALUE, (count - 1) / requested.getPageSize());
        Pageable actual = requested.withPage(Math.min(requested.getPageNumber(), last));
        // The entity alias is deliberately always e, so pagination and count share the same predicate.
        var query = entityManager.createQuery("select e " + from + " order by " + order, type);
        params.forEach(query::setParameter);
        List<T> values = query.setFirstResult(Math.toIntExact(actual.getOffset())).setMaxResults(actual.getPageSize()).getResultList();
        return new PageImpl<>(values, actual, count);
    }

    public Page<Component> searchComponents(ComponentFilterRequestDto filter, Pageable pageable) {
        if (badPrices(filter.priceFrom(), filter.priceTo())) return Page.empty(pageable.withPage(0));
        var hql = new StringBuilder("from Component e where 1=1");
        Map<String, Object> params = new HashMap<>();
        if (filter.componentType() != null) { hql.append(" and e.componentType.id = :type"); params.put("type", filter.componentType()); }
        if (filter.producer() != null) { hql.append(" and e.producer.id = :producer"); params.put("producer", filter.producer()); }
        if (filter.inStock() != null) hql.append(filter.inStock() ? " and e.stockQuantity > 0" : " and e.stockQuantity <= 0");
        words(hql, params, filter.query(), like("e.name"), like("e.producer.name"), like("e.componentType.name"),
                "exists (select 1 from Specification s where s.component = e and " + like("s.value") + ")");
        prices(hql, params, "e.price", filter.priceFrom(), filter.priceTo());
        String order = switch (Objects.toString(filter.sort(), "")) {
            case "price_asc" -> "e.price asc, e.id asc";
            case "price_desc" -> "e.price desc, e.id asc";
            case "name" -> "lower(e.name) asc, e.id asc";
            case "newest" -> "e.id desc";
            default -> "e.id asc";
        };
        return page(Component.class, hql.toString(), order, params, pageable);
    }

    public Page<Build> searchBuilds(BuildFilterRequestDto filter, Pageable pageable) {
        return searchBuilds(filter, pageable, null, true, null, null);
    }

    public Page<Build> searchBuilds(BuildFilterRequestDto filter, Pageable pageable, Long ownerId,
                                    boolean publicOnly, BuildStatus status, BuildVisibility visibility) {
        if (badPrices(filter.priceFrom(), filter.priceTo())) return Page.empty(pageable.withPage(0));
        var hql = new StringBuilder("from Build e where 1=1");
        Map<String, Object> params = new HashMap<>();
        if (publicOnly) hql.append(" and e.visibility = 'PUBLIC'");
        if (ownerId != null) { hql.append(" and e.owner.id = :owner"); params.put("owner", ownerId); }
        if (status != null) { hql.append(" and e.status = :status"); params.put("status", status); }
        if (visibility != null) { hql.append(" and e.visibility = :visibility"); params.put("visibility", visibility); }
        words(hql, params, filter.query(), like("e.name"),
                "exists (select 1 from BuildPartition p where p.build = e and " + like("p.component.name") + ")");
        if (filter.processor() != null && !filter.processor().isBlank()) {
            hql.append(" and exists (select 1 from BuildPartition p where p.build = e and p.component.componentType.code = 'CPU' and lower(p.component.producer.name) = :processor)");
            params.put("processor", filter.processor().trim().toLowerCase(Locale.ROOT));
        }
        String cost = COST;
        prices(hql, params, cost, filter.priceFrom(), filter.priceTo());
        String order = switch (Objects.toString(filter.sort(), "")) {
            case "price_asc" -> cost + " asc, e.id desc";
            case "price_desc" -> cost + " desc, e.id desc";
            case "name" -> "lower(e.name) asc, e.id desc";
            case "oldest" -> "e.creationDate asc, e.id asc";
            default -> "e.creationDate desc, e.id desc";
        };
        return page(Build.class, hql.toString(), order, params, pageable);
    }

    public Page<Producer> searchProducers(ProducerFilterRequestDto filter, Pageable pageable) {
        var hql = new StringBuilder("from Producer e where 1=1");
        Map<String, Object> params = new HashMap<>();
        words(hql, params, filter.query(), like("e.name"), like("e.country"));
        if (filter.country() != null && !filter.country().isBlank()) { hql.append(" and e.country = :country"); params.put("country", filter.country().trim()); }
        String order = "newest".equals(filter.sort()) ? "e.id desc" : "lower(e.name) asc, e.id asc";
        return page(Producer.class, hql.toString(), order, params, pageable);
    }

    public Page<SpecificationType> searchSpecificationTypes(SpecificationTypeFilterRequestDto filter, Pageable pageable) {
        var hql = new StringBuilder("from SpecificationType e where 1=1");
        Map<String, Object> params = new HashMap<>();
        words(hql, params, filter.query(), like("e.name"), like("e.description"), like("e.code"));
        if (filter.valueType() != null) { hql.append(" and e.valueType = :valueType"); params.put("valueType", filter.valueType()); }
        String order = "newest".equals(filter.sort()) ? "e.id desc" : "lower(e.name) asc, e.id asc";
        return page(SpecificationType.class, hql.toString(), order, params, pageable);
    }

    public Page<AppUser> searchUsers(String query, Role role, String sort, Pageable pageable) {
        var hql = new StringBuilder("from AppUser e where 1=1");
        Map<String, Object> params = new HashMap<>();
        words(hql, params, query, like("e.displayName"), like("e.email"));
        if (role != null) { hql.append(" and e.role = :role"); params.put("role", role); }
        return page(AppUser.class, hql.toString(), "name".equals(sort) ? "lower(e.displayName), e.id" : "e.id desc", params, pageable);
    }
}
