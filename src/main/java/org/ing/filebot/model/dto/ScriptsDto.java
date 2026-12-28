package org.ing.filebot.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScriptsDto {

    @NotBlank(message = "script name must not be blank")
    private String name;

    @NotEmpty(message = "matchers must not be empty")
    @Valid
    private List<MatchersDto> matchers;

    @NotNull(message = "action must not be null")
    @Valid
    private ActionDto action;
}
