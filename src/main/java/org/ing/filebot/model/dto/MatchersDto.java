package org.ing.filebot.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MatchersDto {

    @NotBlank(message = "matcherRule must not be blank")
    private String matcherRule;

    @NotBlank(message = "param must not be blank")
    private String param;
}
