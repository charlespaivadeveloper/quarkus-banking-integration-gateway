package com.charlespaiva.gateway.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Schema(name = "AccountPayload", description = "Dados bancarios de identificacao da conta no SPB")
public record AccountPayloadDto(
        @NotBlank(message = "ISPB e obrigatorio")
        @Pattern(regexp = "\\d{8}", message = "ISPB deve conter exatamente 8 digitos numericos")
        @Schema(description = "Codigo ISPB da instituicao financeira (8 digitos)", examples = {"00000000"}, required = true)
        String ispb,

        @NotBlank(message = "Agencia e obrigatoria")
        @Pattern(regexp = "\\d{4}", message = "Agencia deve conter 4 digitos")
        @Schema(description = "Codigo da agencia sem digito", examples = {"0001"}, required = true)
        String branch,

        @NotBlank(message = "Numero da conta e obrigatorio")
        @Pattern(regexp = "\\d{5,12}", message = "Conta deve conter entre 5 e 12 digitos")
        @Schema(description = "Numero da conta corrente com digito", examples = {"1234567"}, required = true)
        String accountNumber
) {
}
