package by.bsu.n1jel.pc.assembler.service;

import by.bsu.n1jel.pc.assembler.entity.Image;
import by.bsu.n1jel.pc.assembler.entity.enums.ObjectType;
import by.bsu.n1jel.pc.assembler.exception.ImageValidationException;
import by.bsu.n1jel.pc.assembler.repository.BuildRepository;
import by.bsu.n1jel.pc.assembler.security.ImageAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@RequiredArgsConstructor
public class GalleryService {
    private final BuildRepository builds;
    private final ImageAccess access;

    @Transactional
    public void reorderBuild(Long id, List<Long> ids) {
        access.store(ObjectType.BUILD, id);
        var images = builds.findById(id).orElseThrow().getImages();
        Set<Long> actual = new HashSet<>(images.stream().map(Image::getId).toList());
        if (ids == null || ids.size() != actual.size() || !actual.equals(new HashSet<>(ids))) {
            throw new ImageValidationException("Передай все фотографии этой сборки без повторов");
        }
        images.sort(Comparator.comparingInt(image -> ids.indexOf(image.getId())));
        for (int i = 0; i < images.size(); i++) images.get(i).setSortOrder(i);
    }
}
