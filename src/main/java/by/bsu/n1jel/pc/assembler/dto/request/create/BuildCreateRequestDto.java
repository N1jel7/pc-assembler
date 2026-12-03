package by.bsu.n1jel.pc.assembler.dto.request.create;

import by.bsu.n1jel.pc.assembler.entity.enums.BuildVisibility;

import lombok.AccessLevel;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Data
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BuildCreateRequestDto {
    BuildVisibility visibility = BuildVisibility.PRIVATE;
    String name;
}
