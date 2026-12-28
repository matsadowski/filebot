package org.ing.filebot.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.ing.filebot.exception.InvalidRequestException;
import org.ing.filebot.exception.ResourceNotFoundException;
import org.ing.filebot.model.dto.FilebotRequestDto;
import org.ing.filebot.service.JsonService;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class JsonServiceImpl implements JsonService {

    private static final String DEFAULT_RULES_RESOURCE = "default-rules.json";
    private final ObjectMapper objectMapper;

    public JsonServiceImpl(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public FilebotRequestDto parseFile(Path jsonFile) {
        if (!Files.exists(jsonFile) || !Files.isRegularFile(jsonFile)) {
            throw new ResourceNotFoundException("Rules JSON file not found: " + jsonFile.getFileName());
        }
        try {
            return objectMapper.readValue(jsonFile.toFile(), FilebotRequestDto.class);
        } catch (IOException ex) {
            throw new InvalidRequestException("Error while parsing rules JSON file: " + jsonFile.getFileName(), ex);
        }
    }

    @Override
    public FilebotRequestDto loadDefaultRules() {
        ClassPathResource resource = new ClassPathResource(DEFAULT_RULES_RESOURCE);
        try (InputStream in = resource.getInputStream()) {
            return objectMapper.readValue(in, FilebotRequestDto.class);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load default rules from classpath: " + DEFAULT_RULES_RESOURCE, ex);
        }
    }
}
