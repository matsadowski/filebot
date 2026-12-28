package org.ing.filebot.service;

import org.ing.filebot.model.dto.MatchersDto;

import java.nio.file.Path;
import java.time.format.DateTimeFormatter;

public interface MatcherRuleService {

    String DATE_PATTERN = "yyyyMMdd";
    DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern(DATE_PATTERN);

    boolean match(Path file, MatchersDto matcher);
}
