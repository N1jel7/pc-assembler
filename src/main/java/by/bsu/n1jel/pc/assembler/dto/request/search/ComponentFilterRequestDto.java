package by.bsu.n1jel.pc.assembler.dto.request.search;

import java.math.BigDecimal;

public record ComponentFilterRequestDto(
        String query,
        Long producer,
        Long componentType,
        BigDecimal priceFrom,
        BigDecimal priceTo,
        Boolean inStock,
        String sort
) {
    public ComponentFilterRequestDto(String query, Long producer, Long componentType, BigDecimal priceFrom, BigDecimal priceTo, Boolean inStock) {
        this(query, producer, componentType, priceFrom, priceTo, inStock, null);
    }
}
