package com.amine.taskflow.comment;

import com.amine.taskflow.card.Card;
import com.amine.taskflow.card.CardAccess;
import com.amine.taskflow.comment.dto.CommentResponse;
import com.amine.taskflow.common.event.BoardEvent;
import com.amine.taskflow.common.event.BoardEventType;
import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.common.web.PageResponse;
import com.amine.taskflow.common.web.SortWhitelist;
import com.amine.taskflow.member.WorkspaceMemberRepository;
import com.amine.taskflow.board.BoardAccess;
import com.amine.taskflow.user.User;
import com.amine.taskflow.user.UserRepository;
import java.time.Clock;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CommentService {

    private static final SortWhitelist SORT =
            new SortWhitelist(Map.of("createdAt", "createdAt"), Sort.by("createdAt", "id"));

    private final CommentRepository comments;
    private final CommentMapper mapper;
    private final CardAccess cardAccess;
    private final BoardAccess boardAccess;
    private final WorkspaceMemberRepository members;
    private final UserRepository users;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<CommentResponse> list(Long cardId, Long userId, Pageable pageable) {
        cardAccess.requireReadable(cardId, userId);
        return PageResponse.of(comments.findByCardId(cardId, SORT.apply(pageable)), mapper::toResponse);
    }

    public CommentResponse add(Long cardId, Long userId, String content) {
        Card card = cardAccess.requireWritable(cardId, userId);
        User author = users.getReferenceById(userId);
        Comment comment = comments.saveAndFlush(new Comment(cardId, author, content.strip()));
        publish(card, userId, BoardEventType.COMMENT_ADDED);
        mention(card, userId, Mentions.in(comment.getContent()));
        return mapper.toResponse(comment);
    }

    public CommentResponse edit(Long commentId, Long userId, String content) {
        Comment comment = find(commentId);
        Card card = requireAuthor(comment, userId);
        Set<String> added = Mentions.in(content);
        added.removeAll(Mentions.in(comment.getContent()));
        comment.edit(content.strip(), clock.instant());
        publish(card, userId, BoardEventType.COMMENT_UPDATED);
        mention(card, userId, added);
        return mapper.toResponse(comment);
    }

    public void delete(Long commentId, Long userId) {
        Comment comment = find(commentId);
        Card card = requireAuthor(comment, userId);
        publish(card, userId, BoardEventType.COMMENT_DELETED);
        comments.delete(comment);
    }

    private Comment find(Long commentId) {
        return comments.findById(commentId)
                .orElseThrow(() -> ApiException.notFound("Commentaire introuvable"));
    }

    private Card requireAuthor(Comment comment, Long userId) {
        Card card = cardAccess.requireWritable(comment.getCardId(), userId);
        if (comment.getAuthor() == null || !comment.getAuthor().getId().equals(userId)) {
            throw ApiException.forbidden("Seul l'auteur d'un commentaire peut le modifier ou le supprimer");
        }
        return card;
    }

    /** Only members of the workspace can be mentioned: anyone else would learn about a private card. */
    private void mention(Card card, Long authorId, Set<String> usernames) {
        if (usernames.isEmpty()) {
            return;
        }
        Long workspaceId = boardAccess.workspaceOf(card.getList().getBoardId());
        Set<Long> mentioned = members.findByWorkspaceIdAndUsernames(workspaceId, usernames).stream()
                .map(member -> member.getUser().getId())
                .filter(id -> !id.equals(authorId))
                .collect(Collectors.toSet());
        if (!mentioned.isEmpty()) {
            events.publishEvent(new UsersMentionedEvent(card.getList().getBoardId(), card.getId(), card.getTitle(),
                    authorId, mentioned));
        }
    }

    private void publish(Card card, Long userId, BoardEventType type) {
        events.publishEvent(new BoardEvent(card.getList().getBoardId(), userId, type, card.getId(),
                Map.of("title", card.getTitle())));
    }
}
