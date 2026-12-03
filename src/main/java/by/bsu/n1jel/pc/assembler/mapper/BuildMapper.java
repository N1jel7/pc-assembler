package by.bsu.n1jel.pc.assembler.mapper;

import by.bsu.n1jel.pc.assembler.dto.request.edit.BuildEditRequestDto;
import by.bsu.n1jel.pc.assembler.dto.request.edit.BuildPartitionEditRequestDto;
import by.bsu.n1jel.pc.assembler.dto.response.BuildInfoResponseDto;
import by.bsu.n1jel.pc.assembler.dto.response.BuildPartitionInfoResponseDto;
import by.bsu.n1jel.pc.assembler.entity.Build;
import by.bsu.n1jel.pc.assembler.entity.BuildPartition;
import by.bsu.n1jel.pc.assembler.entity.Component;
import by.bsu.n1jel.pc.assembler.mapper.decorator.BuildMapperDecorator;
import by.bsu.n1jel.pc.assembler.dto.response.ImageInfoResponseDto;
import by.bsu.n1jel.pc.assembler.entity.Image;
import by.bsu.n1jel.pc.assembler.service.utils.DefaultImageUtil;
import by.bsu.n1jel.pc.assembler.service.utils.ImageUrlUtil;
import org.mapstruct.*;

import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
@DecoratedWith(BuildMapperDecorator.class)
public interface BuildMapper {

    @Mapping(target = "partitions", source = "buildPartitions")
    @Mapping(target = "ownerId", source = "owner.id")
    @Mapping(target = "ownerName", source = "owner.displayName")
    @Mapping(target = "buildId", source = "id")
    @Mapping(target = "avatar", source = "build", qualifiedByName = "getDefaultAvatar")
    @Mapping(target = "coverImages", source = "build", qualifiedByName = "getCoverImages")
    @Mapping(target = "images", source = "images", qualifiedByName = "getImages")
    BuildInfoResponseDto mapToResponseDto(Build build);

    List<BuildInfoResponseDto> mapToResponseDto(List<Build> builds);

    @Mapping(target = "buildId", source = "build", qualifiedByName = "getBuildId")
    @Mapping(target = "componentId", source = "component", qualifiedByName = "getComponentId")
    @Mapping(target = "componentName", source = "component", qualifiedByName = "getComponentName")
    @Mapping(target = "producerName", source = "component", qualifiedByName = "getProducerName")
    @Mapping(target = "componentPrice", source = "component", qualifiedByName = "getComponentPrice")
    @Mapping(target = "componentTypeId", source = "component", qualifiedByName = "getComponentTypeId")
    @Mapping(target = "componentTypeName", source = "component", qualifiedByName = "getComponentTypeName")
    @Mapping(target = "buildPartitionId", source = "id")
    BuildPartitionInfoResponseDto mapToPartitionResponseDto(BuildPartition buildPartition);

    List<BuildPartitionInfoResponseDto> mapToPartitionResponseDto(List<BuildPartition> buildPartitions);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "build", ignore = true)
    @Mapping(target = "component", ignore = true)
    @Mapping(source = "quantity", target = "quantity")
    BuildPartition updatePartition(@MappingTarget BuildPartition buildPartition, BuildPartitionEditRequestDto requestDto);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "buildPartitions", ignore = true)
    @Mapping(target = "creationDate", ignore = true)
    @Mapping(target = "owner", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "draftKey", ignore = true)
    Build updateBuild(@MappingTarget Build build, BuildEditRequestDto requestDto);

    @Named("getComponentTypeName")
    default String getComponentTypeName(Component component) {
        return component.getComponentType().getName();
    }

    @Named("getComponentTypeId")
    default Long getComponentTypeId(Component component) {
        return component.getComponentType().getId();
    }


    @Named("getComponentPrice")
    default String getComponentPrice(Component component) {
        return component.getPrice().toPlainString();
    }

    @Named("getComponentName")
    default String getComponentName(Component component) {
        return component.getName();
    }

    @Named("getProducerName")
    default String getProducerName(Component component) {
        return component.getProducer().getName();
    }

    @Named("getImages")
    default List<ImageInfoResponseDto> getImages(List<Image> images) {
        return ImageUrlUtil.toInfo(images);
    }

    @Named("getDefaultAvatar")
    default String getDefaultAvatar(Build build) {
        if (!build.getImages().isEmpty()) return ImageUrlUtil.url(build.getImages().getFirst().getId());
        return DefaultImageUtil.buildAvatar(build.getName());
    }

    @Named("getCoverImages")
    default List<String> getCoverImages(Build build) {
        if (!build.getImages().isEmpty()) return List.of();
        var priority = List.of(by.bsu.n1jel.pc.assembler.entity.enums.ComponentTypeCode.CASE,
                by.bsu.n1jel.pc.assembler.entity.enums.ComponentTypeCode.GPU,
                by.bsu.n1jel.pc.assembler.entity.enums.ComponentTypeCode.CPU);
        return build.getBuildPartitions().stream().map(BuildPartition::getComponent)
                .filter(java.util.Objects::nonNull).distinct()
                .sorted(java.util.Comparator.comparingInt(c -> {
                    int index = priority.indexOf(c.getComponentType().getCode());
                    return index < 0 ? 99 : index;
                })).limit(3)
                .map(c -> c.getImages().isEmpty()
                        ? DefaultImageUtil.componentAvatar(c.getComponentType().getName(), c.getName())
                        : ImageUrlUtil.url(c.getImages().getFirst().getId())).toList();
    }

    @Named("getBuildId")
    default Long getBuildId(Build build) {
        if (build != null) {
            return build.getId();
        }
        return null;
    }

    @Named("getComponentId")
    default Long getComponentId(Component component) {
        if (component != null) {
            return component.getId();
        }
        return null;
    }
}
