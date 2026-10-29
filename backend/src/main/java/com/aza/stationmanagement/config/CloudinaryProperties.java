package com.aza.stationmanagement.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "cloudinary") //Récupère toutes les propriétés qui commencent par cloudinary
// et associe-les aux attributs de cette classe Java.
public record CloudinaryProperties(

        @NotBlank(message = "La variable CLOUDINARY_CLOUD_NAME est obligatoire")
        String cloudName,

        @NotBlank(message = "La variable CLOUDINARY_API_KEY est obligatoire")
        String apiKey,

        @NotBlank(message = "La variable CLOUDINARY_API_SECRET est obligatoire")
        String apiSecret
) {
}