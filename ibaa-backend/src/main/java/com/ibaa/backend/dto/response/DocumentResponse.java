package com.ibaa.backend.dto.response;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentResponse {

    private Long id;

    private String fileName;

    private String storedFileName;

    private String documentType;

    private String sourceModule;

    private String status;

    private Integer chunkCount;

    private Long fileSize;

    private String contentType;

    private LocalDateTime uploadedAt;

    private LocalDateTime processedAt;
}