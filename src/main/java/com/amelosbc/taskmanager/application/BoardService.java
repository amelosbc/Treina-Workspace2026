package com.amelosbc.taskmanager.application;

import com.amelosbc.taskmanager.application.dto.BoardRequestDTO;
import com.amelosbc.taskmanager.application.dto.BoardResponseDTO;
import com.amelosbc.taskmanager.domain.Board;
import com.amelosbc.taskmanager.domain.BoardNotEmptyException;
import com.amelosbc.taskmanager.domain.BoardRepository;
import com.amelosbc.taskmanager.domain.TaskRepository;
import com.amelosbc.taskmanager.domain.User;
import com.amelosbc.taskmanager.domain.UserRepository;
import com.amelosbc.taskmanager.infrastructure.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service layer responsible for Board business logic, tenant isolation, and hybrid soft delete.
 */
@Service
public class BoardService {

    private final BoardRepository boardRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;

    public BoardService(
            BoardRepository boardRepository,
            UserRepository userRepository,
            TaskRepository taskRepository
    ) {
        this.boardRepository = boardRepository;
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
    }

    /**
     * Retorna todos os quadros ativos do usuário autenticado.
     */
    @Transactional(readOnly = true)
    public List<BoardResponseDTO> getAllBoards(Long userId) {
        return boardRepository.findAllByUserIdAndDeletedAtIsNull(userId)
                .stream()
                .map(BoardResponseDTO::fromDomain)
                .toList();
    }

    /**
     * Cria um novo quadro associado ao usuário.
     */
    @Transactional
    public BoardResponseDTO createBoard(BoardRequestDTO request, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        Board board = new Board(user, request.name(), request.description());
        Board saved = boardRepository.save(board);
        return BoardResponseDTO.fromDomain(saved);
    }

    /**
     * Atualiza metadados (nome, descrição) de um quadro existente.
     */
    @Transactional
    public BoardResponseDTO updateBoard(Long id, BoardRequestDTO request, Long userId) {
        Board board = findActiveBoardForUser(id, userId);

        board.setName(request.name());
        board.setDescription(request.description());

        Board updated = boardRepository.save(board);
        return BoardResponseDTO.fromDomain(updated);
    }

    /**
     * Realiza soft delete híbrido do quadro:
     * bloqueia com {@link BoardNotEmptyException} (409) se houver tarefas ativas e cascade=false;
     * caso cascade=true ou não haja tarefas ativas, exclui o quadro (e em cascata suas tarefas ativas).
     */
    @Transactional
    public void deleteBoard(Long id, Long userId, boolean cascade) {
        Board board = findActiveBoardForUser(id, userId);
        long activeTaskCount = taskRepository.countByBoardIdAndDeletedAtIsNull(id);

        if (activeTaskCount > 0 && !cascade) {
            throw new BoardNotEmptyException(id, activeTaskCount);
        }

        board.markDeleted();
        boardRepository.save(board);

        if (cascade && activeTaskCount > 0) {
            taskRepository.softDeleteAllByBoardId(id, LocalDateTime.now());
        }
    }

    private Board findActiveBoardForUser(Long id, Long userId) {
        return boardRepository.findByIdAndUserIdAndDeletedAtIsNull(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Board not found with id: " + id));
    }
}
