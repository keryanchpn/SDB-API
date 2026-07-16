package com.example.community;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommunityPostRequest(
        @Size(max = 40, message = "L'auteur ne peut pas dépasser 40 caractères")
        String author,
        @NotBlank(message = "Le contenu est obligatoire")
        @Size(max = 2000, message = "Le contenu ne peut pas dépasser 2000 caractères")
        String content) {
}
