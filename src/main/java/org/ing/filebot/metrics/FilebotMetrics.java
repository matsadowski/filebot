package org.ing.filebot.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class FilebotMetrics {

    private final MeterRegistry meterRegistry;
    private final AtomicInteger workspaceFilesCount = new AtomicInteger(0);
    private final AtomicLong workspaceTotalBytes = new AtomicLong(0);

    private final Counter filesScannedCounter;
    private final Counter filesUnmatchedCounter;

    public FilebotMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;

        this.filesScannedCounter = Counter.builder("filebot.files.scanned")
                .description("Total number of files scanned by FileBot rule executions")
                .register(meterRegistry);

        this.filesUnmatchedCounter = Counter.builder("filebot.files.unmatched")
                .description("Total number of scanned files that matched no rule")
                .register(meterRegistry);

        Gauge.builder("filebot.workspace.files.count", workspaceFilesCount, AtomicInteger::get)
                .description("Current number of files in the sandboxed FileBot workspace")
                .register(meterRegistry);

        Gauge.builder("filebot.workspace.total.bytes", workspaceTotalBytes, AtomicLong::get)
                .description("Current total size in bytes of files in the sandboxed FileBot workspace")
                .register(meterRegistry);
    }

    public void recordExecution(boolean dryRun, boolean success, Duration duration) {
        String mode = dryRun ? "dry_run" : "live";
        String status = success ? "success" : "error";

        Counter.builder("filebot.executions")
                .description("Total number of FileBot rule executions")
                .tag("mode", mode)
                .tag("status", status)
                .register(meterRegistry)
                .increment();

        Timer.builder("filebot.execution.duration")
                .description("Duration of FileBot rule executions")
                .tag("mode", mode)
                .register(meterRegistry)
                .record(duration);
    }

    public void recordFilesScanned(int count) {
        if (count > 0) {
            filesScannedCounter.increment(count);
        }
    }

    public void recordFileMatched(String scriptName, String actionName) {
        Counter.builder("filebot.files.matched")
                .description("Total number of files matched by a FileBot script")
                .tag("script", sanitizeTag(scriptName))
                .tag("action", sanitizeTag(actionName))
                .register(meterRegistry)
                .increment();
    }

    public void recordFileUnmatched() {
        filesUnmatchedCounter.increment();
    }

    public void recordAction(String actionName, boolean dryRun, boolean success) {
        Counter.builder("filebot.actions")
                .description("Total number of FileBot actions executed or simulated")
                .tag("action", sanitizeTag(actionName))
                .tag("mode", dryRun ? "dry_run" : "live")
                .tag("status", success ? "success" : "error")
                .register(meterRegistry)
                .increment();
    }

    public void recordMatcherEvaluation(String rule, boolean matched) {
        Counter.builder("filebot.matcher.evaluations")
                .description("Total number of individual matcher rule evaluations")
                .tag("rule", sanitizeTag(rule))
                .tag("matched", Boolean.toString(matched))
                .register(meterRegistry)
                .increment();
    }

    public void recordError(String exceptionType) {
        Counter.builder("filebot.errors")
                .description("Total number of errors handled by FileBot API")
                .tag("exception", sanitizeTag(exceptionType))
                .register(meterRegistry)
                .increment();
    }

    public void updateWorkspaceStats(int fileCount, long totalBytes) {
        workspaceFilesCount.set(fileCount);
        workspaceTotalBytes.set(totalBytes);
    }

    private String sanitizeTag(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        return value.length() > 64 ? value.substring(0, 64) : value;
    }
}
