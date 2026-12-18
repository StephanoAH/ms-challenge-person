package com.pragma.person;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PersonApplicationTests {

    @Test
    void applicationClassExists() {
        assertThat(PersonApplication.class).isNotNull();
    }
}
