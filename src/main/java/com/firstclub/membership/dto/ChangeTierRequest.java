package com.firstclub.membership.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangeTierRequest(
        @NotBlank @Size(max = 64) String tierCode
) {
}
