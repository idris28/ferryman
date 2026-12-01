package dev.ferryman.baseline;

import java.nio.file.Path;
import java.time.Duration;

/** Builds a project as-is to find out whether it starts out green. */
@FunctionalInterface
public interface BaselineRunner {

    BaselineResult run(Path project, Duration timeout);
}
