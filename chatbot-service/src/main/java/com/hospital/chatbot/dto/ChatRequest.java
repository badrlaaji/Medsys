package com.hospital.chatbot.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Requete envoyee par le patient au chatbot
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatRequest {

    /** Renseigné côté serveur à partir du token (la valeur envoyée par le client est ignorée). */
    private Long patientId;

    @NotBlank(message = "La question ne peut pas etre vide")
    private String question;
}
