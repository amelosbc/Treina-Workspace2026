package com.amelosbc.taskmanager.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Task} entities.
 *
 * <p>Provides standard CRUD operations and query methods
 * for Task persistence.</p>
 */
@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    /**
     * Retorna todas as tarefas ativas de um quadro específico, ordenadas por posição.
     */
    List<Task> findAllByBoardIdAndDeletedAtIsNullOrderByPositionAsc(Long boardId);

    /**
     * Retorna todas as tarefas ativas de uma coluna de status específica em um quadro.
     */
    List<Task> findAllByBoardIdAndStatusAndDeletedAtIsNullOrderByPositionAsc(Long boardId, TaskStatus status);

    /**
     * Retorna uma tarefa ativa específica de um quadro por seus IDs.
     */
    Optional<Task> findByIdAndBoardIdAndDeletedAtIsNull(Long id, Long boardId);

    /**
     * Retorna a maior posição atual entre as tarefas ativas de uma coluna.
     * Retorna null caso a coluna não contenha nenhuma tarefa ativa.
     */
    @Query("SELECT MAX(t.position) FROM Task t WHERE t.board.id = :boardId AND t.status = :status AND t.deletedAt IS NULL")
    Integer findMaxPositionByBoardIdAndStatus(@Param("boardId") Long boardId, @Param("status") TaskStatus status);

    /**
     * Busca tarefas ativas com filtros opcionais combinados (status e prioridade).
     */
    @Query("SELECT t FROM Task t WHERE t.board.id = :boardId " +
           "AND (:status IS NULL OR t.status = :status) " +
           "AND (:priority IS NULL OR t.priority = :priority) " +
           "AND t.deletedAt IS NULL " +
           "ORDER BY t.status ASC, t.position ASC")
    List<Task> findTasksWithFilters(@Param("boardId") Long boardId,
                                    @Param("status") TaskStatus status,
                                    @Param("priority") TaskPriority priority);

    /**
     * Conta quantas tarefas ativas (deletedAt IS NULL) pertencem a um quadro.
     */
    long countByBoardIdAndDeletedAtIsNull(Long boardId);

    /**
     * Conta quantas tarefas ativas (deletedAt IS NULL) existem em uma coluna específica de um quadro.
     */
    long countByBoardIdAndStatusAndDeletedAtIsNull(Long boardId, TaskStatus status);

    /**
     * Realiza soft delete em lote de todas as tarefas ativas de um quadro,
     * preservando o deletedAt original de tarefas já excluídas anteriormente.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Task t SET t.deletedAt = :now, t.updatedAt = :now " +
           "WHERE t.board.id = :boardId AND t.deletedAt IS NULL")
    int softDeleteAllByBoardId(@Param("boardId") Long boardId, @Param("now") LocalDateTime now);

    /**
     * Intracoluna (subindo): desloca +1 as tarefas no intervalo [newPosition, oldPosition - 1].
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Task t SET t.position = t.position + 1, t.updatedAt = :now " +
           "WHERE t.board.id = :boardId AND t.status = :status " +
           "AND t.position >= :newPosition AND t.position < :oldPosition " +
           "AND t.deletedAt IS NULL")
    int incrementPositionsInRange(@Param("boardId") Long boardId,
                                  @Param("status") TaskStatus status,
                                  @Param("newPosition") int newPosition,
                                  @Param("oldPosition") int oldPosition,
                                  @Param("now") LocalDateTime now);

    /**
     * Intracoluna (descendo): desloca -1 as tarefas no intervalo [oldPosition + 1, newPosition].
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Task t SET t.position = t.position - 1, t.updatedAt = :now " +
           "WHERE t.board.id = :boardId AND t.status = :status " +
           "AND t.position > :oldPosition AND t.position <= :newPosition " +
           "AND t.deletedAt IS NULL")
    int decrementPositionsInRange(@Param("boardId") Long boardId,
                                  @Param("status") TaskStatus status,
                                  @Param("oldPosition") int oldPosition,
                                  @Param("newPosition") int newPosition,
                                  @Param("now") LocalDateTime now);

    /**
     * Intercoluna (origem) e Soft Delete: fecha a lacuna decrementando posições > position.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Task t SET t.position = t.position - 1, t.updatedAt = :now " +
           "WHERE t.board.id = :boardId AND t.status = :status " +
           "AND t.position > :position AND t.deletedAt IS NULL")
    int decrementPositionsAfter(@Param("boardId") Long boardId,
                                @Param("status") TaskStatus status,
                                @Param("position") int position,
                                @Param("now") LocalDateTime now);

    /**
     * Intercoluna (destino): abre espaço incrementando posições >= targetPosition.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Task t SET t.position = t.position + 1, t.updatedAt = :now " +
           "WHERE t.board.id = :boardId AND t.status = :status " +
           "AND t.position >= :targetPosition AND t.deletedAt IS NULL")
    int incrementPositionsFrom(@Param("boardId") Long boardId,
                               @Param("status") TaskStatus status,
                               @Param("targetPosition") int targetPosition,
                               @Param("now") LocalDateTime now);

    /**
     * Endpoint legado: tarefas ativas dos quadros ativos de um usuário.
     */
    List<Task> findAllByBoardUserIdAndBoardDeletedAtIsNullAndDeletedAtIsNull(Long userId);

    /**
     * Endpoint legado: tarefa ativa de um quadro ativo pertencente ao usuário.
     */
    Optional<Task> findByIdAndBoardUserIdAndBoardDeletedAtIsNullAndDeletedAtIsNull(Long id, Long userId);
}
