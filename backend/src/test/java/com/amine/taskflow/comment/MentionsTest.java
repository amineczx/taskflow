package com.amine.taskflow.comment;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MentionsTest {

    @Test
    void mentionsAreFoundWithoutTheFinalPunctuation() {
        assertThat(Mentions.in("@Sara peux-tu voir avec @demo.user, puis @karim."))
                .containsExactly("sara", "demo.user", "karim");
    }

    @Test
    void emailAddressesAndShortNamesAreNotMentions() {
        assertThat(Mentions.in("écris à contact@taskflow.dev, @ab ou @@nobody")).isEmpty();
    }
}
