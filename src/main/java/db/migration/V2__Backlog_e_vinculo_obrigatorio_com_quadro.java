package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * V2: adiciona o status {@code BACKLOG} e torna o vínculo tarefa-quadro obrigatório (ADR-0004).
 *
 * <p>Escrita em Java, e não em SQL, por dois motivos:</p>
 * <ul>
 *   <li>a V1 criou a restrição {@code CHECK} de status sem nome, e o nome gerado pelo H2 não é
 *       previsível, então a restrição antiga precisa ser localizada pelo catálogo;</li>
 *   <li>se existirem tarefas sem quadro (legado), a migração falha com mensagem explícita,
 *       sem atribuir quadros automaticamente.</li>
 * </ul>
 *
 * <p>Esta migração nunca altera a V1 já aplicada.</p>
 */
public class V2__Backlog_e_vinculo_obrigatorio_com_quadro extends BaseJavaMigration {

    private static final String NOVO_CHECK_STATUS = "ck_tasks_status";

    @Override
    public void migrate(Context context) throws Exception {
        Connection conn = context.getConnection();
        try (Statement st = conn.createStatement()) {
            long semQuadro = contarTarefasSemQuadro(st);
            if (semQuadro > 0) {
                throw new IllegalStateException(
                        "Migração V2 abortada: existem " + semQuadro + " tarefa(s) sem quadro. "
                        + "Associe cada tarefa a um quadro ou exclua-a antes de aplicar esta migração.");
            }

            for (String nome : nomesDaRestricaoDeStatusAntiga(st)) {
                st.executeUpdate("ALTER TABLE tasks DROP CONSTRAINT " + nome);
            }

            st.executeUpdate("ALTER TABLE tasks ADD CONSTRAINT " + NOVO_CHECK_STATUS
                    + " CHECK (status IN ('BACKLOG', 'TO_DO', 'IN_PROGRESS', 'IN_REVIEW', 'DONE'))");

            st.executeUpdate("ALTER TABLE tasks ALTER COLUMN board_id SET NOT NULL");
        }
    }

    private static long contarTarefasSemQuadro(Statement st) throws Exception {
        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM tasks WHERE board_id IS NULL")) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static List<String> nomesDaRestricaoDeStatusAntiga(Statement st) throws Exception {
        List<String> nomes = new ArrayList<>();
        String sql = """
                SELECT c.CONSTRAINT_NAME
                FROM INFORMATION_SCHEMA.CHECK_CONSTRAINTS c
                JOIN INFORMATION_SCHEMA.TABLE_CONSTRAINTS t
                  ON t.CONSTRAINT_SCHEMA = c.CONSTRAINT_SCHEMA
                 AND t.CONSTRAINT_NAME = c.CONSTRAINT_NAME
                WHERE t.TABLE_SCHEMA = CURRENT_SCHEMA
                  AND t.TABLE_NAME = 'TASKS'
                  AND c.CHECK_CLAUSE LIKE '%IN_REVIEW%'
                  AND c.CHECK_CLAUSE NOT LIKE '%BACKLOG%'
                """;
        try (ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                nomes.add(rs.getString(1));
            }
        }
        return nomes;
    }
}
