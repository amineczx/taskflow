package com.amine.taskflow;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.amine.taskflow.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@Transactional
class SchemaIntegrationTest extends AbstractIntegrationTest {

    private static final String INSERT_USER =
            "INSERT INTO users (email, username, password_hash) VALUES (?, ?, 'hash')";

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void flywayCreatesEveryTable() {
        assertThat(jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'", String.class))
                .contains("users", "refresh_tokens", "workspaces", "workspace_members", "invitations", "boards",
                        "board_lists", "cards", "labels", "card_labels", "checklist_items", "comments",
                        "activities", "notifications");
    }

    @Test
    void emailsAreUniqueWhateverTheirCase() {
        jdbc.update(INSERT_USER, "schema@taskflow.dev", "schema_one");

        assertThatThrownBy(() -> jdbc.update(INSERT_USER, "SCHEMA@taskflow.dev", "schema_two"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void everyForeignKeyIsCoveredByAnIndex() {
        // a foreign key is covered when some index starts with its column
        assertThat(jdbc.queryForList("""
                SELECT c.conrelid::regclass || '.' || a.attname
                FROM pg_constraint c
                JOIN pg_attribute a ON a.attrelid = c.conrelid AND a.attnum = c.conkey[1]
                WHERE c.contype = 'f'
                  AND NOT EXISTS (SELECT 1 FROM pg_index i
                                  WHERE i.indrelid = c.conrelid AND i.indkey[0] = c.conkey[1])
                """, String.class)).isEmpty();
    }
}
