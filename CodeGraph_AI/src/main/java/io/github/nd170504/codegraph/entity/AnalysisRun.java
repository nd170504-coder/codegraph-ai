package io.github.nd170504.codegraph.entity;

import io.github.nd170504.codegraph.enums.AnalysisStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "analysis_runs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalysisRun {

    @OneToMany(mappedBy = "analysisRun", cascade = CascadeType.REMOVE)
    @Builder.Default
    private List<ChatSession> chatSessions = new ArrayList<>();

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "analysis_run_id")
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "repository_id", nullable = false)
    private Repository repository;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AnalysisStatus status = AnalysisStatus.PENDING;

    @Column(name = "branch_name")
    private String branchName;

    @Column(name = "commit_hash")
    private String commitHash;

    @Builder.Default
    @Column(name = "file_count", nullable = false)
    private Integer fileCount = 0;

    @Builder.Default
    @Column(name = "class_count", nullable = false)
    private Integer classCount = 0;

    @Builder.Default
    @Column(name = "method_count", nullable = false)
    private Integer methodCount = 0;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @CreationTimestamp
    @Column(name = "create_at")
    private LocalDateTime createdAt;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;
}
