package demo.core;

public final class Slugs {

    private Slugs() {}

    public static String slug(String text) {
        return text.strip().toLowerCase().replaceAll("[^a-z0-9]+", "-");
    }
}
