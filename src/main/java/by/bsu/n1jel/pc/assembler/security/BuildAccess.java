package by.bsu.n1jel.pc.assembler.security;

import by.bsu.n1jel.pc.assembler.entity.Build;
import by.bsu.n1jel.pc.assembler.entity.enums.*;
import by.bsu.n1jel.pc.assembler.repository.BuildRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import static by.bsu.n1jel.pc.assembler.exception.common.ResourceExceptionFactory.buildNotFoundException;

@Component
@RequiredArgsConstructor
public class BuildAccess {
    private final CurrentUser current;
    private final BuildRepository builds;

    public boolean canEdit(Build build) {
        var user = current.optional();
        return user != null && (user.getRole() == Role.ADMIN || build.getOwner().getId().equals(user.getId()));
    }

    public boolean canRead(Build build) {
        return build.getVisibility() == BuildVisibility.PUBLIC || canEdit(build);
    }

    public void read(Build build) {
        if (!canRead(build)) throw buildNotFoundException(build.getId());
    }

    public void edit(Build build) {
        current.required();
        if (!canEdit(build)) throw new AccessDeniedException("Это чужая сборка");
    }

    @Transactional(readOnly = true)
    public void requireEdit(Long id) {
        edit(builds.findById(id).orElseThrow(() -> buildNotFoundException(id)));
    }
}
