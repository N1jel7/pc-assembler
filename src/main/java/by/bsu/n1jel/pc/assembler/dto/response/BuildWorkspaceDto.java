package by.bsu.n1jel.pc.assembler.dto.response;

import java.util.List;

public record BuildWorkspaceDto(BuildInfoResponseDto build, CompatibilityReportDto compatibility,
                                int selectedRequired, int totalRequired, List<String> missing) { }
