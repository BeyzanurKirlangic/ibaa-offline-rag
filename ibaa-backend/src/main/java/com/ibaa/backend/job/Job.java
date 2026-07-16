package com.ibaa.backend.job;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Job {

    private UUID id;

    private JobType type;

    private JobStatus status;

    private Integer progress;

    private String message;

    private Long documentId;

    private LocalDateTime createdAt;

    private LocalDateTime startedAt;

    private LocalDateTime finishedAt;

    private String errorMessage;
}