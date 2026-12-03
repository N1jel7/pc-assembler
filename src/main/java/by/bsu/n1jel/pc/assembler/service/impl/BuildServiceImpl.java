package by.bsu.n1jel.pc.assembler.service.impl;

import by.bsu.n1jel.pc.assembler.entity.enums.BuildVisibility;

import by.bsu.n1jel.pc.assembler.security.CurrentUser;

import by.bsu.n1jel.pc.assembler.security.BuildAccess;

import by.bsu.n1jel.pc.assembler.dao.SearchDao;
import by.bsu.n1jel.pc.assembler.dto.request.create.BuildCreateRequestDto;
import by.bsu.n1jel.pc.assembler.dto.request.create.BuildPartitionCreateRequestDto;
import by.bsu.n1jel.pc.assembler.dto.request.edit.BuildEditRequestDto;
import by.bsu.n1jel.pc.assembler.dto.request.edit.BuildPartitionEditRequestDto;
import by.bsu.n1jel.pc.assembler.dto.request.search.BuildFilterRequestDto;
import by.bsu.n1jel.pc.assembler.dto.response.BuildInfoResponseDto;
import by.bsu.n1jel.pc.assembler.dto.response.BuildPartitionInfoResponseDto;
import by.bsu.n1jel.pc.assembler.entity.Build;
import by.bsu.n1jel.pc.assembler.entity.BuildPartition;
import by.bsu.n1jel.pc.assembler.dto.response.ImageInfoResponseDto;
import by.bsu.n1jel.pc.assembler.entity.Component;
import by.bsu.n1jel.pc.assembler.entity.ComponentType;
import by.bsu.n1jel.pc.assembler.entity.Image;
import by.bsu.n1jel.pc.assembler.entity.enums.ObjectType;
import by.bsu.n1jel.pc.assembler.exception.ImageValidationException;
import by.bsu.n1jel.pc.assembler.exception.InvalidRequestException;
import by.bsu.n1jel.pc.assembler.mapper.BuildMapper;
import by.bsu.n1jel.pc.assembler.repository.BuildPartitionRepository;
import by.bsu.n1jel.pc.assembler.repository.BuildRepository;
import by.bsu.n1jel.pc.assembler.repository.ComponentRepository;
import by.bsu.n1jel.pc.assembler.service.api.BuildService;
import by.bsu.n1jel.pc.assembler.service.api.ImageService;
import by.bsu.n1jel.pc.assembler.service.utils.ImageUrlUtil;
import by.bsu.n1jel.pc.assembler.service.utils.OverallUtil;
import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static by.bsu.n1jel.pc.assembler.exception.common.ResourceExceptionFactory.*;

@Service
@RequiredArgsConstructor
public class BuildServiceImpl implements BuildService {


    private final BuildMapper buildMapper;
    private final BuildRepository buildRepository;
    private final BuildPartitionRepository partitionRepository;
    private final ComponentRepository componentRepository;
    private final SearchDao searchDao;
    private final ImageService imageService;
    private final CurrentUser currentUser;
    private final BuildAccess access;

    private BuildPartition findBuildPartitionById(Long buildPartitionId) {
        return partitionRepository.findById(buildPartitionId)
                .orElseThrow(
                        () -> buildPartitionNotFoundException(buildPartitionId)
                );
    }

    private Build findBuildById(Long buildId) {
        return buildRepository.findById(buildId)
                .orElseThrow(
                        () -> buildNotFoundException(buildId)
                );
    }

    private Component findComponentById(Long componentId) {
        return componentRepository.findById(componentId)
                .orElseThrow(
                        () -> componentNotFoundException(componentId)
                );
    }


    @Override
    @Transactional(readOnly = true)
    public List<BuildInfoResponseDto> getLatestBuilds() {
        return buildMapper.mapToResponseDto(buildRepository.findByVisibilityOrderByCreationDateDesc(
                BuildVisibility.PUBLIC,
                PageRequest.of(0, OverallUtil.getLatestObjectSize())).getContent());
    }

    @Override @Transactional(readOnly = true)
    public List<BuildInfoResponseDto> getMyBuilds() {
        return buildMapper.mapToResponseDto(buildRepository.findByOwnerIdOrderByCreationDateDesc(currentUser.required().getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BuildInfoResponseDto> findBuildsBySearchFilter(BuildFilterRequestDto requestDto, Integer pageNumber) {
        Page<Build> buildPage = searchDao.searchBuilds(requestDto, PageRequest.of(--pageNumber, OverallUtil.getPageSize()));
        return buildPage.map(buildMapper::mapToResponseDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BuildInfoResponseDto> getAllBuildsByPage(Integer pageNumber) {
        Page<Build> buildPage = buildRepository.findByVisibilityOrderByCreationDateDesc(
                BuildVisibility.PUBLIC,
                PageRequest.of(--pageNumber, OverallUtil.getPageSize()));
        return buildPage.map(buildMapper::mapToResponseDto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BuildInfoResponseDto> getAllBuilds() {
        return buildMapper.mapToResponseDto(buildRepository.findAll().stream().filter(access::canRead).toList());
    }

    @Override
    @Transactional
    public BuildInfoResponseDto createBuild(BuildCreateRequestDto requestDto) {
        Build createdBuild = Build.builder()
                .owner(currentUser.required())
                .visibility(requestDto.getVisibility() == null ? BuildVisibility.PRIVATE : requestDto.getVisibility())
                .name(requestDto.getName())
                .build();

        return buildMapper.mapToResponseDto(buildRepository.save(createdBuild));
    }

    @Override
    @Transactional(readOnly = true)
    public BuildInfoResponseDto getBuildById(Long buildId) {
        Build build = findBuildById(buildId);
        access.read(build);
        return buildMapper.mapToResponseDto(build);
    }

    @Override
    @Transactional
    public BuildInfoResponseDto editBuildInfo(BuildEditRequestDto requestDto) {
        Build buildFromDb = findBuildById(requestDto.getBuildId());
        access.edit(buildFromDb);
        buildMapper.updateBuild(buildFromDb, requestDto);

        if (requestDto.getQuantities() != null) {
            requestDto.getQuantities().forEach((partitionId, quantity) -> {
                BuildPartition partition = findBuildPartitionById(partitionId);
                if (!partition.getBuild().getId().equals(buildFromDb.getId())) {
                    throw new InvalidRequestException("Компонент id = %s не входит в эту сборку".formatted(partitionId));
                }
                if (quantity != null) {
                    validateQuantity(partition.getComponent(), quantity);
                    partition.setQuantity(quantity);
                }
            });
        }

        return buildMapper.mapToResponseDto(buildRepository.save(buildFromDb));
    }

    private static void validateQuantity(Component component, Integer quantity) {
        ComponentType type = component.getComponentType();
        if (quantity == null || quantity < type.getMinAmount() || quantity > type.getMaxAmount()) {
            throw new InvalidRequestException(type.getMinAmount().equals(type.getMaxAmount())
                    ? "«%s»: в сборке может быть только %d шт.".formatted(type.getName(), type.getMaxAmount())
                    : "«%s»: количество должно быть от %d до %d".formatted(type.getName(), type.getMinAmount(), type.getMaxAmount()));
        }
    }

    @Override
    @Transactional
    public BuildInfoResponseDto deleteBuildById(Long buildId) {
        Build buildFromDb = findBuildById(buildId);
        access.edit(buildFromDb);
        BuildInfoResponseDto responseDto = buildMapper.mapToResponseDto(buildFromDb);
        imageService.removeFromStorage(buildFromDb.getImages());
        buildRepository.delete(buildFromDb);
        return responseDto;
    }

    @Override
    @Transactional
    public BuildInfoResponseDto createBuild(BuildCreateRequestDto requestDto, List<MultipartFile> images) {
        Build build = findBuildById(createBuild(requestDto).getBuildId());
        imageService.syncImages(build.getImages(), List.of(), images, ObjectType.BUILD, build.getId());
        return buildMapper.mapToResponseDto(build);
    }

    @Override
    @Transactional
    public BuildInfoResponseDto editBuildInfo(BuildEditRequestDto requestDto, List<Long> keptImageIds, List<MultipartFile> images) {
        editBuildInfo(requestDto);
        Build build = findBuildById(requestDto.getBuildId());
        imageService.syncImages(build.getImages(), keptImageIds, images, ObjectType.BUILD, build.getId());
        return buildMapper.mapToResponseDto(build);
    }

    @Override
    @Transactional
    public ImageInfoResponseDto addImage(Long buildId, MultipartFile file) {
        Build build = findBuildById(buildId);
        access.edit(build);
        if (build.getImages().size() >= OverallUtil.getMaxImagesSize()) {
            throw new ImageValidationException("У сборки может быть не больше %d фото".formatted(OverallUtil.getMaxImagesSize()));
        }
        Image image = imageService.store(file, ObjectType.BUILD, buildId);
        build.getImages().add(image);
        return ImageUrlUtil.toInfo(image);
    }

    @Override
    @Transactional
    public BuildPartitionInfoResponseDto createOrEditPartition(BuildPartitionCreateRequestDto requestDto) {

        Build build = findBuildById(requestDto.getBuildId());
        access.edit(build);

        Component component = findComponentById(requestDto.getComponentId());
        Long findableComponentTypeId = component.getComponentType().getId();

        for(BuildPartition buildPartition : build.getBuildPartitions()) {
            if(buildPartition.getComponent().getComponentType().getId().equals(findableComponentTypeId)) {
                return editBuildPartitionInfo(new BuildPartitionEditRequestDto(buildPartition.getId(), requestDto.getComponentId(), requestDto.getQuantity()));
            }
        }

        return createBuildPartition(requestDto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BuildPartitionInfoResponseDto> getAllBuildPartitions() {
        return buildMapper.mapToPartitionResponseDto(partitionRepository.findAll().stream()
                .filter(p -> access.canRead(p.getBuild())).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public BuildPartitionInfoResponseDto getBuildPartitionById(Long buildPartitionId) {
        BuildPartition partition = findBuildPartitionById(buildPartitionId);
        access.read(partition.getBuild());
        return buildMapper.mapToPartitionResponseDto(partition);
    }

    @Override
    @Transactional
    public BuildPartitionInfoResponseDto createBuildPartition(BuildPartitionCreateRequestDto requestDto) {

        BuildPartition createdBuildPartition = BuildPartition.builder()
                .component(findComponentById(requestDto.getComponentId()))
                .build(findBuildById(requestDto.getBuildId()))
                .quantity(requestDto.getQuantity())
                .build();
        access.edit(createdBuildPartition.getBuild());
        validateQuantity(createdBuildPartition.getComponent(), createdBuildPartition.getQuantity());

        return buildMapper.mapToPartitionResponseDto(partitionRepository.save(createdBuildPartition));
    }

    @Override
    @Transactional
    public BuildPartitionInfoResponseDto editBuildPartitionInfo(BuildPartitionEditRequestDto requestDto) {
        BuildPartition buildPartitionFromDb = findBuildPartitionById(requestDto.buildPartitionId());
        access.edit(buildPartitionFromDb.getBuild());
        buildPartitionFromDb = buildMapper.updatePartition(buildPartitionFromDb, requestDto);
        editDifficultBuildPartitionInfo(buildPartitionFromDb, requestDto);
        validateQuantity(buildPartitionFromDb.getComponent(), buildPartitionFromDb.getQuantity());

        return buildMapper.mapToPartitionResponseDto(partitionRepository.save(buildPartitionFromDb));
    }

    @Override
    @Transactional
    public BuildPartitionInfoResponseDto deleteBuildPartitionById(Long buildPartitionId) {
        BuildPartition buildPartitionFromDb = findBuildPartitionById(buildPartitionId);
        access.edit(buildPartitionFromDb.getBuild());
        BuildPartitionInfoResponseDto responseDto = buildMapper.mapToPartitionResponseDto(buildPartitionFromDb);
        partitionRepository.delete(buildPartitionFromDb);
        return responseDto;
    }

    private void editDifficultBuildPartitionInfo(BuildPartition buildPartition, BuildPartitionEditRequestDto requestDto) {

        if (requestDto.componentId() != null) {
            buildPartition.setComponent(findComponentById(requestDto.componentId()));
        }

    }
}
