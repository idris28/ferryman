package dev.ferryman.git;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * A throwaway clone of the repository that contains a project, at its HEAD commit (with its submodules and Git LFS
 * files, see {@link GitRepository#checkOutSubmodulesAndLfs}), so a build can run without
 * touching the user's folder (Maven writes {@code target/} into the folder it builds). Closing it deletes the
 * clone; if that fails, {@link #leftOver()} says where it is.
 */
public final class TemporaryClone implements AutoCloseable {

    private final Path folder;
    private final Path project;
    private Optional<Path> leftOver = Optional.empty();

    private TemporaryClone(Path folder, Path project) {
        this.folder = folder;
        this.project = project;
    }

    /** Clones the repository containing {@code project} into a new folder under {@code parent}. */
    public static TemporaryClone of(Path project, Path parent) {
        Path real = realPath(project);
        GitRepository repository = GitRepository.open(real);
        Path relative = repository.root().relativize(real);
        Path folder;
        try {
            Files.createDirectories(parent);
            folder = Files.createTempDirectory(parent, "ferryman-baseline-");
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create a folder for the baseline clone", e);
        }
        TemporaryClone clone = new TemporaryClone(folder, null);
        try {
            GitRepository copy = repository.cloneHeadTo(folder.resolve(repository.root().getFileName()));
            copy.checkOutSubmodulesAndLfs(repository);
            return new TemporaryClone(folder, copy.root().resolve(relative));
        } catch (RuntimeException e) {
            clone.close();
            throw e;
        }
    }

    /** Like {@link #of(Path, Path)}, under the system's temporary folder. */
    public static TemporaryClone of(Path project) {
        return of(project, Path.of(System.getProperty("java.io.tmpdir")));
    }

    /** The project inside the clone. */
    public Path project() {
        return project;
    }

    /** The clone's folder when {@link #close()} could not delete it. */
    public Optional<Path> leftOver() {
        return leftOver;
    }

    @Override
    public void close() {
        if (!Files.exists(folder)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(folder)) {
            List<Path> paths = walk.sorted(Comparator.reverseOrder()).toList();
            for (Path path : paths) {
                Files.deleteIfExists(path);
            }
        } catch (IOException | UncheckedIOException e) {
            leftOver = Optional.of(folder);
        }
    }

    private static Path realPath(Path path) {
        try {
            return path.toRealPath();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
