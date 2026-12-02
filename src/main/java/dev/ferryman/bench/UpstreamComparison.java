package dev.ferryman.bench;

import dev.ferryman.git.DiffStats;
import dev.ferryman.git.GitRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Ferryman's upgrade next to the maintainers' own Boot 4 upgrade of the same app: lines and files each side
 * changed, from the pinned commit. Upstream commits often carry other changes too, so this is a size comparison
 * and a file overlap, not a correctness score.
 *
 * @param bothFiles     files changed by Ferryman and upstream
 * @param ferrymanOnly  files only Ferryman changed
 * @param upstreamOnly  files only upstream changed
 */
public record UpstreamComparison(
        String upstreamCommit,
        int ferrymanFiles,
        int ferrymanAdded,
        int ferrymanDeleted,
        int upstreamFiles,
        int upstreamAdded,
        int upstreamDeleted,
        List<String> bothFiles,
        List<String> ferrymanOnly,
        List<String> upstreamOnly) {

    public UpstreamComparison {
        Objects.requireNonNull(upstreamCommit, "upstreamCommit");
        bothFiles = List.copyOf(bothFiles);
        ferrymanOnly = List.copyOf(ferrymanOnly);
        upstreamOnly = List.copyOf(upstreamOnly);
    }

    /**
     * @param repository  a clone that has both Ferryman's branch head and the upstream commit
     * @param pinned      the commit Ferryman started from
     * @param ferrymanHead the end of Ferryman's branch
     */
    public static UpstreamComparison of(GitRepository repository, String pinned, String ferrymanHead,
            String upstreamCommit) {
        return of(upstreamCommit, repository.diffStats(pinned, ferrymanHead), repository.diffStats(pinned, upstreamCommit));
    }

    static UpstreamComparison of(String upstreamCommit, DiffStats ferryman, DiffStats upstream) {
        Set<String> ours = paths(ferryman);
        Set<String> theirs = paths(upstream);
        return new UpstreamComparison(upstreamCommit,
                ferryman.filesChanged(), ferryman.insertions(), ferryman.deletions(),
                upstream.filesChanged(), upstream.insertions(), upstream.deletions(),
                ours.stream().filter(theirs::contains).toList(),
                ours.stream().filter(path -> !theirs.contains(path)).toList(),
                theirs.stream().filter(path -> !ours.contains(path)).toList());
    }

    private static Set<String> paths(DiffStats stats) {
        Set<String> paths = new LinkedHashSet<>();
        stats.files().forEach(file -> paths.add(file.path()));
        return paths;
    }
}
