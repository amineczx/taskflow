package com.amine.taskflow.list;

import com.amine.taskflow.board.BoardAccess;
import com.amine.taskflow.board.BoardRepository;
import com.amine.taskflow.common.event.BoardEvent;
import com.amine.taskflow.common.event.BoardEventType;
import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.common.position.Positions;
import com.amine.taskflow.list.dto.ListResponse;
import com.amine.taskflow.member.Role;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BoardListService {

    // bounds the size of a board snapshot
    private static final int MAX_LISTS = 50;

    private final BoardListRepository lists;
    private final BoardRepository boards;
    private final BoardAccess boardAccess;
    private final BoardListMapper mapper;
    private final ApplicationEventPublisher events;

    public ListResponse create(Long boardId, Long userId, String title) {
        boardAccess.requireWritable(boardId, userId, Role.ADMIN);
        boards.lockById(boardId);
        List<BoardList> existing = lists.findByBoardIdOrderByPosition(boardId);
        if (existing.size() >= MAX_LISTS) {
            throw ApiException.conflict("Un tableau est limité à " + MAX_LISTS + " colonnes");
        }
        BoardList list = lists.save(new BoardList(boardId, title.strip(),
                Positions.after(existing.isEmpty() ? null : existing.getLast().getPosition())));
        publish(list, userId, BoardEventType.LIST_CREATED);
        return mapper.toResponse(list);
    }

    public ListResponse rename(Long listId, Long userId, String title) {
        BoardList list = require(listId, userId);
        list.setTitle(title.strip());
        publish(list, userId, BoardEventType.LIST_UPDATED);
        return mapper.toResponse(list);
    }

    public ListResponse move(Long listId, Long userId, Long afterListId) {
        BoardList list = require(listId, userId);
        boards.lockById(list.getBoardId());
        List<BoardList> siblings = new ArrayList<>(lists.findByBoardIdOrderByPosition(list.getBoardId()));
        siblings.removeIf(other -> other.getId().equals(listId));
        int index = 0;
        if (afterListId != null) {
            index = siblings.stream().map(BoardList::getId).toList().indexOf(afterListId) + 1;
            if (index == 0) {
                throw ApiException.invalidField("afterListId", "n'est pas une colonne de ce tableau");
            }
        }
        list.setPosition(Positions.insertAt(siblings, index, BoardList::getPosition, BoardList::setPosition));
        publish(list, userId, BoardEventType.LIST_MOVED);
        return mapper.toResponse(list);
    }

    public void delete(Long listId, Long userId) {
        BoardList list = require(listId, userId);
        publish(list, userId, BoardEventType.LIST_DELETED);
        lists.delete(list);
    }

    private BoardList require(Long listId, Long userId) {
        BoardList list = lists.findById(listId)
                .orElseThrow(() -> ApiException.notFound("Colonne introuvable"));
        boardAccess.requireWritable(list.getBoardId(), userId, Role.ADMIN);
        return list;
    }

    private void publish(BoardList list, Long userId, BoardEventType type) {
        events.publishEvent(new BoardEvent(list.getBoardId(), userId, type, null,
                Map.of("listId", list.getId(), "title", list.getTitle())));
    }
}
