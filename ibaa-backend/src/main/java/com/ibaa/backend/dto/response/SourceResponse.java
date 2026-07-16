package com.ibaa.backend.dto.response;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SourceResponse {

    private String documentId;

    private String fileName;

    private String pageNumber;

    private String chunkIndex;

    private String preview;

    private String openUrl;
}