package com.ibaa.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "documents")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fileName;

    private String storedFileName;

    @Column(length = 1000)
    private String filePath;

    private String contentType;

    private Long fileSize;

    private String documentType;

    private String sourceModule;

    @Enumerated(EnumType.STRING)
    private DocumentStatus status;

    private Integer chunkCount;

    private LocalDateTime uploadedAt;

    private LocalDateTime processedAt;
}