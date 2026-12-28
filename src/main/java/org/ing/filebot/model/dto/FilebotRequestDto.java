package org.ing.filebot.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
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
public class FilebotRequestDto {

    /**
     * Directory relative to the configured sandboxed workspace root. Defaults to ".".
     */
    @Builder.Default
    private String targetDirectory = ".";

    /**
     * When true, evaluates rules and reports planned actions without modifying files on disk.
     */
    @Builder.Default
    private boolean dryRun = false;

    @NotEmpty(message = "scripts must not be empty")
    @Valid
    private List<ScriptsDto> scripts;
}
