package by.bsu.n1jel.pc.assembler.security;

import by.bsu.n1jel.pc.assembler.entity.Image;
import by.bsu.n1jel.pc.assembler.entity.enums.ObjectType;
import by.bsu.n1jel.pc.assembler.repository.BuildRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import static by.bsu.n1jel.pc.assembler.exception.common.ResourceExceptionFactory.imageNotFoundException;

@Component @RequiredArgsConstructor
public class ImageAccess {
    private final BuildRepository builds;
    private final BuildAccess access;
    private final CurrentUser current;

    public void read(Image image) {
        var build = builds.findByImageId(image.getId());
        if (build.isPresent()) access.read(build.get());
        else if ("build".equals(image.getBucket()) && !current.isAdmin()) throw imageNotFoundException(image.getId());
    }

    public void delete(Image image) {
        var build = builds.findByImageId(image.getId());
        if (build.isPresent()) access.edit(build.get());
        else requireAdmin();
    }

    public void store(ObjectType type, Long id) {
        if (type == ObjectType.BUILD) access.requireEdit(id);
        else requireAdmin();
    }

    private void requireAdmin() {
        if (!current.isAdmin()) throw new AccessDeniedException("Только администратор может менять каталог");
    }
}
