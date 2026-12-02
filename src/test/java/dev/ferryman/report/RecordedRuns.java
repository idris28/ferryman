package dev.ferryman.report;

import dev.ferryman.runstore.Attempt;
import dev.ferryman.runstore.RunStore;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.List;

/** The run folders in {@code src/test/resources/runs/}, made by {@link RecordedRunsReplayTest}. */
final class RecordedRuns {

    static final List<String> NAMES = List.of("jackson3", "security7", "test-weakening");

    private RecordedRuns() {}

    static Path dir(String name) {
        try {
            return Path.of(RecordedRuns.class.getResource("/runs/" + name + "/run.json").toURI()).getParent();
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    static RunFacts run(String name) {
        return RunFacts.read(dir(name));
    }

    static List<Attempt> attempts(String name) {
        return RunStore.open(dir(name)).attempts();
    }

    static ReportFacts facts(String name) {
        return ReportFacts.from(run(name), attempts(name));
    }
}
