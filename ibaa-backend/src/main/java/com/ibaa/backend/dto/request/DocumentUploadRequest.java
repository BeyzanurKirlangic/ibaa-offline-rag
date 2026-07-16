package com.ibaa.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DocumentUploadRequest {

    @NotBlank(message = "Modül bilgisi boş olamaz")
    private String sourceModule;

    @NotBlank(message = "Belge türü boş olamaz")
    private String documentType;
}