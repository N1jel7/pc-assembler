package by.bsu.n1jel.pc.assembler.dto.request.search;

public record ProducerFilterRequestDto(
        String query,
        String country,
        String sort
) {
    public ProducerFilterRequestDto(String query, String country) { this(query, country, null); }
}
