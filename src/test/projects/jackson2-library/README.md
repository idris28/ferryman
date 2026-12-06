# Fixture: jackson2-library

A Spring Boot 3.5.6 app that diffs JSON documents with zjsonpatch 0.4.16, whose `JsonDiff.asJson` only takes Jackson 2
`JsonNode`s, the way netzgrafik does. Five tests (`ChangeTrackerTest`) pin the patches it produces.

## What the recipe does (recorded, rewrite-spring 6.37.1, parent 4.2.0)

It moves `ChangeTracker`'s imports to `tools.jackson.databind`, including the nodes passed to zjsonpatch, so the
build fails with one error (`maven-output/jackson2-library-after-recipe.txt`):

    ChangeTracker.java:[21,32] incompatible types: tools.jackson.databind.JsonNode cannot be converted to
    com.fasterxml.jackson.databind.JsonNode

Keeping Jackson 2 for that one call (a Jackson 2 `ObjectMapper` for zjsonpatch's input, the result read back into
Jackson 3) makes it green with all 5 tests (`jackson2-library-kept-jackson2.txt`). That is a person's choice, so
Ferryman blocks the error as JACKSON2_ONLY_LIBRARY with the options, without a model call
(`Jackson2OnlyLibraryFixLoopTest`).
