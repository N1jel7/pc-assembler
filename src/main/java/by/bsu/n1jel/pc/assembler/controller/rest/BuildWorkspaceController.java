package by.bsu.n1jel.pc.assembler.controller.rest;

import by.bsu.n1jel.pc.assembler.dto.request.create.BuildPartitionCreateRequestDto;
import by.bsu.n1jel.pc.assembler.dto.request.edit.BuildEditRequestDto;
import by.bsu.n1jel.pc.assembler.dto.response.BuildWorkspaceDto;
import by.bsu.n1jel.pc.assembler.entity.enums.BuildVisibility;
import by.bsu.n1jel.pc.assembler.exception.InvalidRequestException;
import by.bsu.n1jel.pc.assembler.security.BuildAccess;
import by.bsu.n1jel.pc.assembler.service.BuildWorkspaceService;
import by.bsu.n1jel.pc.assembler.service.api.BuildService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/configurator") @RequiredArgsConstructor
public class BuildWorkspaceController {
    private final BuildService builds;
    private final BuildWorkspaceService workspace;
    private final BuildAccess access;

    @GetMapping("/{id}") public BuildWorkspaceDto get(@PathVariable Long id) { return workspace.workspace(id); }

    @GetMapping("/components")
    public BuildWorkspaceService.PickerPage components(@RequestParam Long type,
            @RequestParam(defaultValue = "") String query, @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) Long buildId) {
        return workspace.picker(type, query, page, buildId);
    }

    @PostMapping("/start") public BuildWorkspaceDto start(@RequestBody Start request) {
        return workspace.workspace(builds.startDraft(request.name(), request.componentId(), request.draftKey()).getBuildId());
    }

    @PatchMapping("/{id}") public BuildWorkspaceDto save(@PathVariable Long id, @RequestBody BuildEditRequestDto request) {
        request.setBuildId(id);
        builds.editBuildInfo(request);
        return workspace.workspace(id);
    }

    @PostMapping("/{id}/component") public BuildWorkspaceDto select(@PathVariable Long id, @RequestBody Selection request) {
        builds.createOrEditPartition(new BuildPartitionCreateRequestDto(request.componentId(), id, 1));
        return workspace.workspace(id);
    }

    @DeleteMapping("/{id}/partitions/{partitionId}")
    public BuildWorkspaceDto remove(@PathVariable Long id, @PathVariable Long partitionId) {
        access.requireEdit(id);
        if (!id.equals(builds.getBuildPartitionById(partitionId).getBuildId()))
            throw new InvalidRequestException("Компонент не входит в эту сборку");
        builds.deleteBuildPartitionById(partitionId);
        return workspace.workspace(id);
    }

    @PostMapping("/{id}/finish") public BuildWorkspaceDto finish(@PathVariable Long id, @RequestBody Finish request) {
        builds.finishBuild(id, request.visibility());
        return workspace.workspace(id);
    }

    public record Start(String name, Long componentId, String draftKey) { }
    public record Selection(Long componentId) { }
    public record Finish(BuildVisibility visibility) { }
}
