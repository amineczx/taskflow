package com.amine.taskflow.board;

import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.member.Role;
import com.amine.taskflow.member.WorkspaceAccess;
import com.amine.taskflow.member.WorkspaceMember;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Permissions on a board, and on everything it contains, are those of its workspace. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BoardAccess {

    public record Granted(Board board, Role role) {
    }

    private final BoardRepository boards;
    private final WorkspaceAccess access;

    public Granted require(Long boardId, Long userId, Role minimum) {
        Board board = boards.findById(boardId)
                .orElseThrow(() -> ApiException.notFound("Ressource introuvable"));
        WorkspaceMember member = access.require(board.getWorkspaceId(), userId, minimum);
        return new Granted(board, member.getRole());
    }

    /** For services that already checked the access to the board. */
    public Long workspaceOf(Long boardId) {
        return boards.findById(boardId)
                .orElseThrow(() -> ApiException.notFound("Ressource introuvable"))
                .getWorkspaceId();
    }

    /** Same check for a change to the content: an archived board is read only. */
    public Board requireWritable(Long boardId, Long userId, Role minimum) {
        Board board = require(boardId, userId, minimum).board();
        if (board.isArchived()) {
            throw ApiException.conflict("Ce tableau est archivé : restaurez-le pour le modifier");
        }
        return board;
    }
}
