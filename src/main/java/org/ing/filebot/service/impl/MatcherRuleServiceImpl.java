package org.ing.filebot.service.impl;

import org.ing.filebot.exception.InvalidRequestException;
import org.ing.filebot.metrics.FilebotMetrics;
import org.ing.filebot.model.dto.MatchersDto;
import org.ing.filebot.service.MatcherRuleService;
import org.ing.filebot.service.constant.MatcherRule;
import org.ing.filebot.service.utils.FileUtils;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Objects;

@Service
public class MatcherRuleServiceImpl implements MatcherRuleService {

    private final FilebotMetrics metrics;

    public MatcherRuleServiceImpl(FilebotMetrics metrics) {
        this.metrics = metrics;
    }

    @Override
    public boolean match(Path file, MatchersDto matcher) {
        MatcherRule rule;
        try {
            rule = MatcherRule.fromType(matcher.getMatcherRule());
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException(ex.getMessage(), ex);
        }

        boolean matched = switch (rule) {
            case EXTENSION_IS -> extensionIs(file, matcher.getParam());
            case EXTENSION_IS_NOT -> !extensionIs(file, matcher.getParam());
            case NAME_CONTAINS -> nameContains(file, matcher.getParam());
            case MODIFIED_DATE_GREATER_THEN -> modifiedDateGreaterThen(file, matcher.getParam());
            case MODIFIED_DATE_LESS_THEN -> modifiedDateLessThen(file, matcher.getParam());
        };

        metrics.recordMatcherEvaluation(rule.getType(), matched);
        return matched;
    }

    boolean extensionIs(Path file, String param) {
        return Objects.equals(FileUtils.getExtension(file).orElse(null), param);
    }

    boolean nameContains(Path file, String param) {
        return file.getFileName().toString().contains(param);
    }

    boolean modifiedDateGreaterThen(Path file, String paramDate) {
        LocalDate fileDate = getLastModifiedDate(file);
        LocalDate threshold = parseDate(paramDate);
        return fileDate.isAfter(threshold);
    }

    boolean modifiedDateLessThen(Path file, String paramDate) {
        LocalDate fileDate = getLastModifiedDate(file);
        LocalDate threshold = parseDate(paramDate);
        return fileDate.isBefore(threshold);
    }

    private LocalDate parseDate(String paramDate) {
        try {
            return LocalDate.parse(paramDate, DATE_FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new InvalidRequestException(
                    "Invalid date '" + paramDate + "'. Expected format: " + DATE_PATTERN, ex);
        }
    }

    private LocalDate getLastModifiedDate(Path file) {
        try {
            return Files.getLastModifiedTime(file).toInstant().atZone(ZoneOffset.UTC).toLocalDate();
        } catch (IOException ex) {
            throw new InvalidRequestException("Unable to read last modified date for file: " + file.getFileName(), ex);
        }
    }
}
