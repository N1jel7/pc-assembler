package by.bsu.n1jel.pc.assembler.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.util.*;

/** Links preserve search state without reading POST bodies or carrying credentials. */
public class SearchLinks {
    private static final Set<String> ALLOWED = Set.of("query", "sort", "page", "producer", "componentType", "inStock",
            "priceFrom", "priceTo", "processor", "country", "valueType", "status", "visibility", "role", "buildId", "returnUrl");
    private final String path;
    private final Map<String, String> values = new LinkedHashMap<>();

    public SearchLinks(HttpServletRequest request) {
        path = request.getRequestURI();
        String query = request.getQueryString();
        if (query == null) {
            if ("GET".equals(request.getMethod())) request.getParameterMap().forEach((key, entries) -> {
                if (ALLOWED.contains(key) && entries.length > 0 && !entries[0].isBlank()) values.put(key, entries[0]);
            });
            return;
        }
        for (String part : query.split("&")) {
            String[] pair = part.split("=", 2);
            try {
                String key = URLDecoder.decode(pair[0], StandardCharsets.UTF_8);
                String value = pair.length > 1 ? URLDecoder.decode(pair[1], StandardCharsets.UTF_8) : "";
                if (ALLOWED.contains(key) && !value.isBlank()) values.put(key, value);
            } catch (IllegalArgumentException ignored) { }
        }
    }

    public String value(String key) { return values.getOrDefault(key, ""); }
    public boolean has(String key) { return values.containsKey(key); }
    public List<String> filterKeys() {
        return values.keySet().stream().filter(k -> !Set.of("page", "sort", "buildId", "returnUrl").contains(k))
                .filter(k -> !(path.equals("/components/select") && k.equals("componentType"))).toList();
    }
    public String label(String key) {
        String value = value(key);
        return switch (key) {
            case "query" -> "Поиск: «" + value + "»";
            case "priceFrom" -> "От " + value + " BYN";
            case "priceTo" -> "До " + value + " BYN";
            case "producer" -> "Производитель";
            case "componentType" -> "Тип компонента";
            case "inStock" -> Set.of("true", "yes", "1").contains(value) ? "В наличии" : "Нет в наличии";
            case "processor" -> "Процессор: " + value;
            case "country" -> value;
            case "status" -> "DRAFT".equals(value) ? "Черновики" : "Готовые";
            case "visibility" -> "PUBLIC".equals(value) ? "Публичные" : "Приватные";
            case "role" -> "ADMIN".equals(value) ? "Администраторы" : "Пользователи";
            default -> "Тип значения: " + value;
        };
    }
    public boolean filtered() {
        return values.keySet().stream().anyMatch(k -> !Set.of("page", "sort", "buildId", "returnUrl").contains(k)
                && !(path.equals("/components/select") && k.equals("componentType")));
    }
    public String url(String key, Object value) {
        Map<String, String> next = new LinkedHashMap<>(values);
        if (!"page".equals(key)) next.remove("page");
        if (value == null || value.toString().isBlank()) next.remove(key); else next.put(key, value.toString());
        return link(next);
    }
    public String without(String key) { return url(key, null); }
    public String tab(String key, String value) {
        Map<String, String> next = new LinkedHashMap<>(values);
        next.remove("page"); next.remove("status"); next.remove("visibility");
        if (key != null && !key.isBlank() && value != null && !value.isBlank()) next.put(key, value);
        return link(next);
    }
    public String reset() {
        Map<String, String> next = new LinkedHashMap<>();
        if (path.equals("/components/select")) {
            for (String key : List.of("componentType", "buildId", "returnUrl")) if (values.containsKey(key)) next.put(key, values.get(key));
        }
        return link(next);
    }
    private String link(Map<String, String> params) {
        if (params.isEmpty()) return path;
        return path + "?" + params.entrySet().stream()
                .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(java.util.stream.Collectors.joining("&"));
    }
    public String priceError() {
        try {
            BigDecimal from = has("priceFrom") ? new BigDecimal(value("priceFrom")) : null;
            BigDecimal to = has("priceTo") ? new BigDecimal(value("priceTo")) : null;
            if ((from != null && from.signum() < 0) || (to != null && to.signum() < 0)) return "Цена не может быть отрицательной.";
            if (from != null && to != null && from.compareTo(to) > 0) return "Цена «от» не должна быть больше цены «до».";
        } catch (NumberFormatException ignored) { return "Укажи цену числом."; }
        return null;
    }
}
