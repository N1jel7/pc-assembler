package by.bsu.n1jel.pc.assembler.service.api;

import by.bsu.n1jel.pc.assembler.dto.request.create.BuildPartitionCreateRequestDto;
import by.bsu.n1jel.pc.assembler.dto.request.edit.BuildEditRequestDto;
import by.bsu.n1jel.pc.assembler.dto.request.create.BuildCreateRequestDto;
import by.bsu.n1jel.pc.assembler.dto.request.edit.BuildPartitionEditRequestDto;
import by.bsu.n1jel.pc.assembler.dto.request.search.BuildFilterRequestDto;
import by.bsu.n1jel.pc.assembler.dto.response.BuildInfoResponseDto;
import by.bsu.n1jel.pc.assembler.dto.response.BuildPartitionInfoResponseDto;
import by.bsu.n1jel.pc.assembler.dto.response.ImageInfoResponseDto;
import org.springframework.web.multipart.MultipartFile;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;

import java.util.List;

public interface BuildService {
    Page<BuildInfoResponseDto> searchMyBuilds(BuildFilterRequestDto filter, by.bsu.n1jel.pc.assembler.entity.enums.BuildStatus status,
            by.bsu.n1jel.pc.assembler.entity.enums.BuildVisibility visibility, int page);
    Page<BuildInfoResponseDto> searchAllBuilds(BuildFilterRequestDto filter, by.bsu.n1jel.pc.assembler.entity.enums.BuildStatus status,
            by.bsu.n1jel.pc.assembler.entity.enums.BuildVisibility visibility, int page);
    BuildInfoResponseDto startDraft(String name, Long componentId, String draftKey);
    BuildInfoResponseDto finishBuild(Long buildId, by.bsu.n1jel.pc.assembler.entity.enums.BuildVisibility visibility);
    List<BuildInfoResponseDto> getMyBuilds();

    // BUILDS

    List<BuildInfoResponseDto> getLatestBuilds();

    Page<BuildInfoResponseDto> findBuildsBySearchFilter(BuildFilterRequestDto requestDto, Integer pageNumber);

    Page<BuildInfoResponseDto> getAllBuildsByPage(Integer pageNumber);

    List<BuildInfoResponseDto> getAllBuilds();

    BuildInfoResponseDto getBuildById(Long buildId);

    BuildInfoResponseDto createBuild(BuildCreateRequestDto requestDto);

    BuildInfoResponseDto editBuildInfo(BuildEditRequestDto requestDto);

    BuildInfoResponseDto deleteBuildById(Long buildId);

    // IMAGES

    BuildInfoResponseDto createBuild(BuildCreateRequestDto requestDto, List<MultipartFile> images);

    BuildInfoResponseDto editBuildInfo(BuildEditRequestDto requestDto, List<Long> keptImageIds, List<MultipartFile> images);

    ImageInfoResponseDto addImage(Long buildId, MultipartFile file);

    // BUILD PARTITIONS

    BuildPartitionInfoResponseDto createOrEditPartition(BuildPartitionCreateRequestDto requestDto);

    List<BuildPartitionInfoResponseDto> getAllBuildPartitions();

    BuildPartitionInfoResponseDto getBuildPartitionById(Long buildPartitionId);

    BuildPartitionInfoResponseDto createBuildPartition(BuildPartitionCreateRequestDto requestDto);

    BuildPartitionInfoResponseDto editBuildPartitionInfo(BuildPartitionEditRequestDto requestDto);

    BuildPartitionInfoResponseDto deleteBuildPartitionById(Long buildPartitionId);
}
