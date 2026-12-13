package com.amine.taskflow.board;

import com.amine.taskflow.board.dto.BoardDetailResponse;
import com.amine.taskflow.board.dto.BoardResponse;
import com.amine.taskflow.board.dto.CreateBoardRequest;
import com.amine.taskflow.card.CardQueryService;
import com.amine.taskflow.common.event.BoardEvent;
import com.amine.taskflow.common.event.BoardEventType;
import com.amine.taskflow.common.web.PageResponse;
import com.amine.taskflow.common.web.SortWhitelist;
import com.amine.taskflow.label.LabelMapper;
import com.amine.taskflow.label.LabelRepository;
import com.amine.taskflow.list.BoardListRepository;
import com.amine.taskflow.member.Role;
import com.amine.taskflow.member.WorkspaceAccess;
import com.amine.taskflow.member.WorkspaceMemberRepository;
import com.amine.taskflow.user.dto.UserSummary;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BoardService {

    private static final SortWhitelist SORT = new SortWhitelist(
            Map.of("title", "title", "createdAt", "createdAt", "updatedAt", "updatedAt"),
            Sort.by("title"));

    private final BoardRepository boards;
    private final BoardAccess boardAccess;
    private final WorkspaceAccess workspaceAccess;
    private final BoardMapper mapper;
    private final BoardListRepository lists;
    private final LabelRepository labels;
    private final LabelMapper labelMapper;
    private final CardQueryService cards;
    private final WorkspaceMemberRepository members;
    private final ApplicationEventPublisher events;

    public BoardResponse create(Long workspaceId, Long userId, CreateBoardRequest request) {
        workspaceAccess.require(workspaceId, userId, Role.ADMIN);
        Board board = boards.saveAndFlush(new Board(workspaceId, request.title().strip(), request.color()));
        publish(board, userId, BoardEventType.BOARD_CREATED);
        return mapper.toResponse(board);
    }

    @Transactional(readOnly = true)
    public PageResponse<BoardResponse> list(Long workspaceId, Long userId, boolean archived, Pageable pageable) {
        workspaceAccess.require(workspaceId, userId, Role.VIEWER);
        return PageResponse.of(boards.findByWorkspaceIdAndArchived(workspaceId, archived, SORT.apply(pageable)),
                mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public PageResponse<BoardResponse> recent(Long userId, Pageable pageable) {
        // the order is part of the meaning of this list: any requested sort is ignored
        Pageable page = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        return PageResponse.of(boards.findRecent(userId, page), mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public BoardDetailResponse detail(Long boardId, Long userId) {
        BoardAccess.Granted granted = boardAccess.require(boardId, userId, Role.VIEWER);
        var cardsByList = cards.activeCardsByList(boardId);
        List<BoardDetailResponse.Column> columns = lists.findByBoardIdOrderByPosition(boardId).stream()
                .map(list -> new BoardDetailResponse.Column(list.getId(), list.getTitle(), list.getPosition(),
                        cardsByList.getOrDefault(list.getId(), List.of())))
                .toList();
        List<UserSummary> people = members
                .findByWorkspaceId(granted.board().getWorkspaceId(), Pageable.unpaged(Sort.by("user.username")))
                .map(member -> new UserSummary(member.getUser().getId(), member.getUser().getUsername()))
                .getContent();
        return new BoardDetailResponse(mapper.toResponse(granted.board()), granted.role(), columns,
                labels.findByBoardIdOrderByName(boardId).stream().map(labelMapper::toResponse).toList(), people);
    }

    public BoardResponse update(Long boardId, Long userId, CreateBoardRequest request) {
        Board board = boardAccess.requireWritable(boardId, userId, Role.ADMIN);
        board.setTitle(request.title().strip());
        board.setColor(request.color());
        publish(board, userId, BoardEventType.BOARD_UPDATED);
        return mapper.toResponse(board);
    }

    public BoardResponse setArchived(Long boardId, Long userId, boolean archived) {
        Board board = boardAccess.require(boardId, userId, Role.ADMIN).board();
        if (board.isArchived() != archived) {
            board.setArchived(archived);
            publish(board, userId, archived ? BoardEventType.BOARD_ARCHIVED : BoardEventType.BOARD_RESTORED);
        }
        return mapper.toResponse(board);
    }

    public void delete(Long boardId, Long userId) {
        Board board = boardAccess.require(boardId, userId, Role.ADMIN).board();
        publish(board, userId, BoardEventType.BOARD_DELETED);
        boards.delete(board);
    }

    private void publish(Board board, Long userId, BoardEventType type) {
        events.publishEvent(new BoardEvent(board.getId(), userId, type, null, Map.of("title", board.getTitle())));
    }
}
