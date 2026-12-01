package dev.ferryman.git;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Per-file line counts of a commit, from {@code git diff --numstat --no-renames}. */
public record DiffStats(List<FileChange> files) {

    /**
     * @param added   lines added (0 for binary files)
     * @param deleted lines deleted (0 for binary files)
     * @param binary  git reports {@code -} for line counts of binary files
     */
    public record FileChange(String path, int added, int deleted, boolean binary) {

        public FileChange {
            Objects.requireNonNull(path, "path");
        }
    }

    public DiffStats {
        files = List.copyOf(files);
    }

    public static DiffStats parseNumstat(String numstat) {
        List<FileChange> files = new ArrayList<>();
        for (String line : numstat.split("\\R")) {
            if (line.isBlank()) {
                continue;
            }
            String[] parts = line.split("\t", 3);
            if (parts.length != 3) {
                throw new IllegalArgumentException("Not a --numstat line: " + line);
            }
            boolean binary = parts[0].equals("-") && parts[1].equals("-");
            files.add(new FileChange(
                    parts[2], binary ? 0 : Integer.parseInt(parts[0]), binary ? 0 : Integer.parseInt(parts[1]), binary));
        }
        return new DiffStats(files);
    }

    public int filesChanged() {
        return files.size();
    }

    public int insertions() {
        return files.stream().mapToInt(FileChange::added).sum();
    }

    public int deletions() {
        return files.stream().mapToInt(FileChange::deleted).sum();
    }

    public boolean isEmpty() {
        return files.isEmpty();
    }

    /** Like git's own summary: {@code 7 files changed, +40 -32}. */
    public String summary() {
        return filesChanged() + (filesChanged() == 1 ? " file" : " files") + " changed, +" + insertions() + " -"
                + deletions();
    }
}
