package by.bsu.n1jel.pc.assembler.service;

import by.bsu.n1jel.pc.assembler.dto.request.search.ComponentFilterRequestDto;
import by.bsu.n1jel.pc.assembler.dto.response.*;
import by.bsu.n1jel.pc.assembler.entity.Build;
import by.bsu.n1jel.pc.assembler.entity.enums.ComponentTypeCode;
import by.bsu.n1jel.pc.assembler.repository.BuildRepository;
import by.bsu.n1jel.pc.assembler.security.BuildAccess;
import by.bsu.n1jel.pc.assembler.service.api.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import static by.bsu.n1jel.pc.assembler.entity.enums.ComponentTypeCode.*;
import static by.bsu.n1jel.pc.assembler.exception.common.ResourceExceptionFactory.buildNotFoundException;

@Service @RequiredArgsConstructor
public class BuildWorkspaceService {
    private final BuildService builds;
    private final BuildRepository repository;
    private final BuildAccess access;
    private final CompatibilityService compatibility;
    private final ComponentService components;

    @Transactional(readOnly = true)
    public BuildWorkspaceDto workspace(Long id) {
        access.requireEdit(id);
        return describe(id);
    }

    @Transactional(readOnly = true)
    public BuildWorkspaceDto describe(Long id) {
        BuildInfoResponseDto dto = builds.getBuildById(id);
        Build build = repository.findById(id).orElseThrow(() -> buildNotFoundException(id));
        Set<ComponentTypeCode> codes = new HashSet<>();
        build.getBuildPartitions().forEach(p -> codes.add(p.getComponent().getComponentType().getCode()));
        Map<ComponentTypeCode, String> required = new LinkedHashMap<>();
        required.put(CPU, "Процессор"); required.put(MOTHERBOARD, "Материнская плата");
        required.put(RAM, "Оперативная память"); required.put(PSU, "Блок питания"); required.put(CASE, "Корпус");
        boolean needsGpu = build.getBuildPartitions().stream()
                .filter(p -> p.getComponent().getComponentType().getCode() == CPU)
                .flatMap(p -> p.getComponent().getSpecifications().stream())
                .anyMatch(s -> "integrated_graphics".equals(s.getType().getCode()) && "false".equals(s.getValue()));
        if (needsGpu) required.put(GPU, "Видеокарта");
        List<String> missing = new ArrayList<>();
        required.forEach((code, label) -> { if (!codes.contains(code)) missing.add(label); });
        if (Collections.disjoint(codes, Set.of(STORAGE, SSD, HDD))) missing.add("Накопитель");
        int total = required.size() + 1;
        return new BuildWorkspaceDto(dto, compatibility.checkBuild(id), total - missing.size(), total, missing);
    }

    @Transactional(readOnly = true)
    public PickerPage picker(Long type, String query, int page, Long buildId) {
        components.getComponentTypeById(type);
        if (buildId != null) access.requireEdit(buildId);
        var result = components.findComponentsBySearchFilter(
                new ComponentFilterRequestDto(query, null, type, null, null, null), Math.max(1, page));
        Map<Long, List<CompatibilityIssueDto>> issues = buildId == null ? Map.of()
                : compatibility.checkCandidates(buildId, result.getContent().stream().map(ComponentInfoResponseDto::getId).toList());
        List<PickerItem> items = result.getContent().stream().map(c ->
                        new PickerItem(c, issues.getOrDefault(c.getId(), List.of())))
                .sorted(Comparator.comparing(c -> !c.issues().isEmpty())).toList();
        return new PickerPage(items, result.getNumber() + 1, result.getTotalPages(), result.getTotalElements());
    }

    public record PickerItem(ComponentInfoResponseDto component, List<CompatibilityIssueDto> issues) { }
    public record PickerPage(List<PickerItem> items, int page, int totalPages, long totalElements) { }
}
