package com.krikbuzz.live.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(@JsonAlias("text") @NotBlank @Size(max = 500) String message) {
}
