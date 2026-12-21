package io.github.nd170504.codegraph.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "message_references")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MessageReference {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "message_reference_id")
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "message_id", nullable = false)
    private ChatMessage message;

    @Column(name = "file_path", nullable = false, columnDefinition = "TEXT")
    private String filePath;

    @Column(name = "start_line")
    private Integer startLine;

    @Column(name = "end_line")
    private Integer endLine;

    @Column(name = "symbol_name", columnDefinition = "TEXT")
    private String symbolName;

    @Column(name = "snippet", columnDefinition = "TEXT")
    private String snippet;
}
