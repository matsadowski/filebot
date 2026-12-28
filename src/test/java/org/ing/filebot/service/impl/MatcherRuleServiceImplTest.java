package org.ing.filebot.service.impl;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.ing.filebot.exception.InvalidRequestException;
import org.ing.filebot.metrics.FilebotMetrics;
import org.ing.filebot.model.dto.MatchersDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MatcherRuleServiceImplTest {

    @TempDir
    Path tempDir;

    private Path sampleFile;
    private SimpleMeterRegistry registry;
    private MatcherRuleServiceImpl matcherRuleService;

    @BeforeEach
    void setUp() throws IOException {
        registry = new SimpleMeterRegistry();
        matcherRuleService = new MatcherRuleServiceImpl(new FilebotMetrics(registry));
        sampleFile = tempDir.resolve("RAPORT_2021.json");
        Files.writeString(sampleFile, "{}");
        Files.setLastModifiedTime(sampleFile,
                FileTime.from(LocalDate.of(2021, 6, 15).atStartOfDay(ZoneOffset.UTC).toInstant()));
    }

    @Test
    void shouldMatchExtensionRules() {
        assertThat(matcherRuleService.match(sampleFile, new MatchersDto("extensionIs", "json"))).isTrue();
        assertThat(matcherRuleService.match(sampleFile, new MatchersDto("extensionIs", "pdf"))).isFalse();
        assertThat(matcherRuleService.match(sampleFile, new MatchersDto("extensionIsNot", "pdf"))).isTrue();
        assertThat(matcherRuleService.match(sampleFile, new MatchersDto("extensionIsNot", "json"))).isFalse();
    }

    @Test
    void shouldMatchNameContains() {
        assertThat(matcherRuleService.match(sampleFile, new MatchersDto("nameContains", "RAPORT"))).isTrue();
        assertThat(matcherRuleService.match(sampleFile, new MatchersDto("nameContains", "IMG"))).isFalse();
    }

    @Test
    void shouldMatchModifiedDateBoundaries() {
        assertThat(matcherRuleService.match(sampleFile, new MatchersDto("modifiedDateGreaterThen", "20200101"))).isTrue();
        assertThat(matcherRuleService.match(sampleFile, new MatchersDto("modifiedDateGreaterThen", "20210615"))).isFalse();
        assertThat(matcherRuleService.match(sampleFile, new MatchersDto("modifiedDateLessThen", "20220101"))).isTrue();
        assertThat(matcherRuleService.match(sampleFile, new MatchersDto("modifiedDateLessThen", "20210615"))).isFalse();
    }

    @Test
    void shouldRejectInvalidDateFormatAndUnknownRule() {
        assertThatThrownBy(() -> matcherRuleService.match(sampleFile, new MatchersDto("modifiedDateLessThen", "15-06-2021")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("yyyyMMdd");

        assertThatThrownBy(() -> matcherRuleService.match(sampleFile, new MatchersDto("doesNotExist", "x")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("Unknown matcherRule");
    }

    @Test
    void shouldRecordMicrometerEvaluationCounters() {
        matcherRuleService.match(sampleFile, new MatchersDto("extensionIs", "json"));
        double count = registry.get("filebot.matcher.evaluations")
                .tag("rule", "extensionIs")
                .tag("matched", "true")
                .counter()
                .count();
        assertThat(count).isEqualTo(1.0);
    }
}
