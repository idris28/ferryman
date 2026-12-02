package dev.ferryman.bench;

import dev.ferryman.git.GitException;
import dev.ferryman.process.ProcessResult;
import dev.ferryman.process.ProcessRunner;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Gets benchmark apps onto the host without running any of their code: one bare mirror per app in the cache
 * ({@code <cache>/<id>.git}), fetched once, then a fresh local clone per run at the pinned commit on branch
 * {@code main}. Nothing is ever pushed. Hooks are disabled for every git command, as everywhere in Ferryman.
 *
 * <p>The pinned and upstream commits are tagged in the mirror ({@code ferryman/pinned}, {@code ferryman/upstream})
 * so every clone has them, even when no branch points at them any more.
 */
public final class GitClones {

    static final Duration TIMEOUT = Duration.ofMinutes(15);
    static final String PINNED_TAG = "ferryman/pinned";
    static final String UPSTREAM_TAG = "ferryman/upstream";

    private final String git;
    private final Path cache;

    public GitClones(String git, Path cache) {
        this.git = Objects.requireNonNull(git, "git");
        this.cache = Objects.requireNonNull(cache, "cache");
    }

    /** {@code ~/.ferryman/bench-cache} */
    public static Path defaultCache() {
        return Path.of(System.getProperty("user.home"), ".ferryman", "bench-cache");
    }

    /** The app's mirror, cloned on first use, with the pinned (and upstream) commit fetched and tagged. */
    public Path mirror(BenchApp app) {
        Path mirror = cache.resolve(app.id() + ".git");
        try {
            Files.createDirectories(cache);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create " + cache, e);
        }
        if (!Files.isDirectory(mirror)) {
            run(cache, "clone", "--quiet", "--mirror", app.repo(), mirror.toString());
        }
        ensure(mirror, app.commit(), PINNED_TAG);
        app.upstream().ifPresent(upstream -> ensure(mirror, upstream, UPSTREAM_TAG));
        return mirror;
    }

    /** Fetches {@code commit} if the mirror doesn't have it, and points {@code tag} at it. */
    private void ensure(Path mirror, String commit, String tag) {
        if (!has(mirror, commit)) {
            run(mirror, "fetch", "--quiet", "origin", commit);
            if (!has(mirror, commit)) {
                throw new GitException("Commit " + commit + " is not in " + mirror);
            }
        }
        run(mirror, "tag", "--force", tag, commit);
    }

    private boolean has(Path repository, String commit) {
        return git(repository, "cat-file", "-e", commit + "^{commit}").succeeded();
    }

    /**
     * A new clone of the app at its pinned commit, on branch {@code main}, in {@code folder} (which must not exist).
     *
     * @return the Maven project folder: the clone, or the app's module inside it
     */
    public Path checkout(BenchApp app, Path folder) {
        if (Files.exists(folder)) {
            throw new IllegalArgumentException(folder + " already exists");
        }
        Path mirror = mirror(app);
        try {
            Files.createDirectories(folder.getParent());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create " + folder.getParent(), e);
        }
        run(folder.getParent(), "clone", "--quiet", "--no-checkout", mirror.toString(), folder.toString());
        run(folder, "checkout", "--quiet", "-B", "main", app.commit());
        return app.module().isEmpty() ? folder : folder.resolve(app.module());
    }

    private void run(Path folder, String... args) {
        ProcessResult result = git(folder, args);
        if (!result.succeeded()) {
            throw new GitException("git " + String.join(" ", args) + " failed in " + folder + ": "
                    + (result.timedOut() ? "timed out" : result.stderr().strip()));
        }
    }

    private ProcessResult git(Path folder, String... args) {
        List<String> command = new ArrayList<>(List.of(git,
                "-c", "core.hooksPath=/dev/null",
                "-c", "commit.gpgSign=false",
                "-c", "advice.detachedHead=false"));
        command.addAll(List.of(args));
        return ProcessRunner.run(command, folder, null, TIMEOUT, () -> {});
    }
}
