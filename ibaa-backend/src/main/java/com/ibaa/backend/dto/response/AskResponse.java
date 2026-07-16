package com.ibaa.backend.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AskResponse {

    private String answer;

    private List<SourceResponse> sources;
}