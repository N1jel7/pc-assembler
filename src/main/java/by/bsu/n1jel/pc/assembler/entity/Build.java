package by.bsu.n1jel.pc.assembler.entity;

import by.bsu.n1jel.pc.assembler.entity.enums.BuildVisibility;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.springframework.format.annotation.DateTimeFormat;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "builds")
@Data
public class Build {
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private by.bsu.n1jel.pc.assembler.entity.enums.BuildStatus status = by.bsu.n1jel.pc.assembler.entity.enums.BuildStatus.DRAFT;

    @Column(name = "draft_key", length = 36)
    private String draftKey;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    @ToString.Exclude
    private AppUser owner;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BuildVisibility visibility = BuildVisibility.PRIVATE;
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @ToString.Exclude // TODO временно
    @OneToMany(mappedBy = "build", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<BuildPartition> buildPartitions = new ArrayList<>();

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "creation_date", nullable = false)
    @CreationTimestamp
    private Timestamp creationDate;

    @ToString.Exclude
    @Builder.Default
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinTable(
            name = "builds_images",
            joinColumns = @JoinColumn(name = "build_id"),
            inverseJoinColumns = @JoinColumn(name = "image_id")
    )
    @OrderBy("sortOrder ASC, id ASC")
    private List<Image> images = new ArrayList<>();
}
