package com.ibaa.backend.document.parser;



import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParsedPage {

    private Long documentId;

    private String fileName;

    private int pageNumber;

    private String text;
}