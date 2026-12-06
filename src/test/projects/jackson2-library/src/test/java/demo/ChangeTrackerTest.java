package demo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ChangeTrackerTest {

    @Autowired
    ChangeTracker tracker;

    @Test
    void noChangeGivesAnEmptyPatch() throws Exception {
        assertThat(tracker.changeCount("{\"a\":1}", "{\"a\":1}")).isZero();
    }

    @Test
    void aChangedValueIsAReplace() throws Exception {
        assertThat(tracker.diff("{\"a\":1}", "{\"a\":2}").toString())
                .isEqualTo("[{\"op\":\"replace\",\"path\":\"/a\",\"value\":2}]");
    }

    @Test
    void anAddedFieldIsAnAdd() throws Exception {
        assertThat(tracker.diff("{}", "{\"b\":true}").get(0).get("op").asText()).isEqualTo("add");
    }

    @Test
    void aRemovedFieldIsARemove() throws Exception {
        assertThat(tracker.diff("{\"c\":\"x\"}", "{}").get(0).get("op").asText()).isEqualTo("remove");
    }

    @Test
    void countsEveryChange() throws Exception {
        assertThat(tracker.changeCount("{\"a\":1,\"b\":2}", "{\"a\":3,\"c\":4}")).isEqualTo(3);
    }
}
