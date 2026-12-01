package dev.ferryman.rewrite;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class StageRefusedExceptionTest {

    @Test
    void keepsTheMessage() {
        assertThat(new StageRefusedException("Branch ferryman/boot4 already exists."))
                .hasMessage("Branch ferryman/boot4 already exists.")
                .hasNoCause();
    }
}
