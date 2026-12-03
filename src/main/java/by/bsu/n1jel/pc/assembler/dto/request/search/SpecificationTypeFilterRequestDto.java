package by.bsu.n1jel.pc.assembler.dto.request.search;

public record SpecificationTypeFilterRequestDto(
        String query,
        by.bsu.n1jel.pc.assembler.entity.enums.SpecValueType valueType,
        String sort
) {
    public SpecificationTypeFilterRequestDto(String query) { this(query, null, null); }
}
