package org.ing.filebot.service;

import org.ing.filebot.model.dto.FilebotRequestDto;

import java.nio.file.Path;

public interface JsonService {

    FilebotRequestDto parseFile(Path jsonFile);

    FilebotRequestDto loadDefaultRules();
}
