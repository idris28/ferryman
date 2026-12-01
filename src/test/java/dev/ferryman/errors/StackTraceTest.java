package dev.ferryman.errors;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class StackTraceTest {

    private static final List<String> TRACE = List.of(
            "java.lang.IllegalStateException: Failed to load ApplicationContext",
            "\tat org.springframework.test.context.cache.DefaultContextCache.put(DefaultContextCache.java:214)",
            "\tat java.base/java.util.ArrayList.forEach(ArrayList.java:1596)",
            "\tat com.example.shop.OrderService.place(OrderService.java:41) ~[classes/:na]",
            "\tat com.example.shop.OrderServiceTests.places(OrderServiceTests.java:18)",
            "Caused by: org.springframework.beans.factory.BeanCreationException: Error creating bean",
            "\tat org.springframework.beans.Foo.bar(Native Method)",
            "\t... 52 more",
            "Caused by: org.postgresql.util.PSQLException: FATAL: role \"petclinic\" does not exist",
            "\t... 53 more");

    @Test
    void readsExceptionFramesAndCauses() {
        StackTrace trace = StackTrace.parse(TRACE);

        assertThat(trace.exception()).isEqualTo("java.lang.IllegalStateException: Failed to load ApplicationContext");
        assertThat(trace.frames()).hasSize(5);
        assertThat(trace.frames().get(1)).isEqualTo(new StackTrace.Frame("java.util.ArrayList", "forEach", "ArrayList.java", 1596));
        assertThat(trace.frames().get(4).line()).isNull();
        assertThat(trace.rootCause()).isEqualTo("org.postgresql.util.PSQLException: FATAL: role \"petclinic\" does not exist");
    }

    @Test
    void findsTheFirstAppFrame() {
        StackTrace trace = StackTrace.parse(TRACE);

        assertThat(trace.firstFrameIn(List.of("com.example.shop")))
                .map(StackTrace.Frame::sourcePath)
                .contains("com/example/shop/OrderService.java");
        assertThat(trace.firstFrameIn(List.of()))
                .map(StackTrace.Frame::line)
                .contains(41);
        assertThat(trace.firstFrameIn(List.of("org.other"))).isEmpty();
    }

    @Test
    void rootCauseIsTheExceptionWithoutCauses() {
        assertThat(StackTrace.parse(List.of("java.lang.IllegalStateException: boom")).rootCause())
                .isEqualTo("java.lang.IllegalStateException: boom");
    }
}
