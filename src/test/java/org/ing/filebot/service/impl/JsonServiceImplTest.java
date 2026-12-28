package org.ing.filebot.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.ing.filebot.exception.InvalidRequestException;
import org.ing.filebot.exception.ResourceNotFoundException;
import org.ing.filebot.model.dto.FilebotRequestDto;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonServiceImplTest {

    private final JsonServiceImpl jsonService = new JsonServiceImpl(new ObjectMapper());

    @Test
    void shouldParseValidRulesFile() {
        Path path = Path.of("src/test/resources/data/valid-rules.json");
        FilebotRequestDto parsed = jsonService.parseFile(path);

        assertThat(parsed.isDryRun()).isTrue();
        assertThat(parsed.getScripts()).hasSize(1);
        assertThat(parsed.getScripts().getFirst().getName()).isEqualTo("Delete non-PDF reports");
        assertThat(parsed.getScripts().getFirst().getAction().getActionName()).isEqualTo("delete");
    }

    @Test
    void shouldThrowOnInvalidJsonAndMissingFile() {
        assertThatThrownBy(() -> jsonService.parseFile(Path.of("src/test/resources/data/invalid-rules.json")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("Error while parsing rules JSON");

        assertThatThrownBy(() -> jsonService.parseFile(Path.of("src/test/resources/data/missing.json")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldLoadDefaultRulesFromClasspath() {
        FilebotRequestDto defaults = jsonService.loadDefaultRules();
        assertThat(defaults.getScripts()).hasSize(2);
    }
}
