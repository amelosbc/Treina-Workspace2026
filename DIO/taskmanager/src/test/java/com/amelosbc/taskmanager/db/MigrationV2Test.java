package com.amelosbc.taskmanager.db;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testa a migração V2 isoladamente, em bancos H2 em memória dedicados a cada caso.
 */
class MigrationV2Test {

    private static String newDatabaseUrl() {
        return "jdbc:h2:mem:migv2_" + UUID.randomUUID().toString().replace("-", "") + ";DB_CLOSE_DELAY=-1";
    }

    private static Flyway flyway(String url, String target) {
        var config = Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("classpath:db/migration");
        if (target != null) {
            config.target(target);
        }
        return config.load();
    }

    @Test
    @DisplayName("V2 aplica em banco limpo, aceita status BACKLOG e exige vínculo com quadro")
    void appliesOnCleanDatabase() throws SQLException {
        String url = newDatabaseUrl();

        flyway(url, null).migrate();

        try (Connection conn = DriverManager.getConnection(url, "sa", "");
             Statement st = conn.createStatement()) {
            st.executeUpdate("INSERT INTO users (clerk_user_id, email, created_at) "
                    + "VALUES ('user_migv2', 'migv2@example.com', CURRENT_TIMESTAMP)");
            st.executeUpdate("INSERT INTO boards (user_id, name, created_at) "
                    + "VALUES (1, 'Quadro', CURRENT_TIMESTAMP)");

            assertThat(columnIsNullable(conn, "BOARD_ID")).isFalse();
            assertThat(insertTaskWithStatus(conn, "BACKLOG")).isTrue();
            assertThat(insertTaskWithStatus(conn, "NAO_EXISTE")).isFalse();
        }
    }

    @Test
    @DisplayName("V2 falha com mensagem clara quando há tarefa sem quadro")
    void failsWithClearMessageWhenTaskWithoutBoardExists() throws SQLException {
        String url = newDatabaseUrl();

        flyway(url, "1").migrate();

        try (Connection conn = DriverManager.getConnection(url, "sa", "");
             Statement st = conn.createStatement()) {
            st.executeUpdate("INSERT INTO tasks (title, status, priority, position, completed, created_at) "
                    + "VALUES ('Órfã', 'TO_DO', 'MEDIUM', 0, FALSE, CURRENT_TIMESTAMP)");
        }

        assertThatThrownBy(() -> flyway(url, null).migrate())
                .isInstanceOf(FlywayException.class)
                .satisfies(ex -> assertThat(rootMessage(ex))
                        .contains("1 tarefa(s) sem quadro")
                        .contains("Associe"));
    }

    private static String rootMessage(Throwable ex) {
        Throwable current = ex;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage();
    }

    private static boolean columnIsNullable(Connection conn, String column) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getColumns(null, null, "TASKS", column)) {
            assertThat(rs.next()).isTrue();
            return rs.getInt("NULLABLE") == java.sql.DatabaseMetaData.columnNullable;
        }
    }

    /**
     * Tenta inserir uma tarefa no quadro 1 com o status informado.
     * Retorna true se o banco aceitou o insert.
     */
    private static boolean insertTaskWithStatus(Connection conn, String status) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.executeUpdate("INSERT INTO tasks (board_id, title, status, priority, position, completed, created_at) "
                    + "VALUES (1, 'x', '" + status + "', 'MEDIUM', 0, FALSE, CURRENT_TIMESTAMP)");
            return true;
        } catch (SQLException e) {
            return false;
        }
    }
}
