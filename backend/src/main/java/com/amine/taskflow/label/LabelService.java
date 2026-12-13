package com.amine.taskflow.label;

import com.amine.taskflow.board.BoardAccess;
import com.amine.taskflow.common.event.BoardEvent;
import com.amine.taskflow.common.event.BoardEventType;
import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.label.dto.LabelRequest;
import com.amine.taskflow.label.dto.LabelResponse;
import com.amine.taskflow.member.Role;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class LabelService {

    private static final int MAX_LABELS = 50;

    private final LabelRepository labels;
    private final BoardAccess boardAccess;
    private final LabelMapper mapper;
    private final ApplicationEventPublisher events;

    public LabelResponse create(Long boardId, Long userId, LabelRequest request) {
        boardAccess.requireWritable(boardId, userId, Role.ADMIN);
        if (labels.countByBoardId(boardId) >= MAX_LABELS) {
            throw ApiException.conflict("Un tableau est limité à " + MAX_LABELS + " étiquettes");
        }
        checkNameIsFree(boardId, request.name().strip(), null);
        Label label = labels.save(new Label(boardId, request.name().strip(), request.color()));
        publish(label, userId, BoardEventType.LABEL_CREATED);
        return mapper.toResponse(label);
    }

    public LabelResponse update(Long labelId, Long userId, LabelRequest request) {
        Label label = require(labelId, userId);
        checkNameIsFree(label.getBoardId(), request.name().strip(), labelId);
        label.setName(request.name().strip());
        label.setColor(request.color());
        publish(label, userId, BoardEventType.LABEL_UPDATED);
        return mapper.toResponse(label);
    }

    public void delete(Long labelId, Long userId) {
        Label label = require(labelId, userId);
        publish(label, userId, BoardEventType.LABEL_DELETED);
        labels.delete(label);
    }

    private Label require(Long labelId, Long userId) {
        Label label = labels.findById(labelId)
                .orElseThrow(() -> ApiException.notFound("Étiquette introuvable"));
        boardAccess.requireWritable(label.getBoardId(), userId, Role.ADMIN);
        return label;
    }

    private void checkNameIsFree(Long boardId, String name, Long ownId) {
        labels.findByBoardIdAndNameIgnoreCase(boardId, name)
                .filter(other -> !other.getId().equals(ownId))
                .ifPresent(other -> {
                    throw ApiException.conflict("name", "Une étiquette porte déjà ce nom");
                });
    }

    private void publish(Label label, Long userId, BoardEventType type) {
        events.publishEvent(new BoardEvent(label.getBoardId(), userId, type, null,
                Map.of("labelId", label.getId(), "name", label.getName())));
    }
}
