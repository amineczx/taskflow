package com.amine.taskflow.card;

import com.amine.taskflow.board.BoardAccess;
import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.member.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Loads a card only for someone allowed to do what they are about to do with it. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CardAccess {

    private final CardRepository cards;
    private final BoardAccess boardAccess;

    public Card requireReadable(Long cardId, Long userId) {
        Card card = find(cardId);
        boardAccess.require(card.getList().getBoardId(), userId, Role.VIEWER);
        return card;
    }

    public Card requireWritable(Long cardId, Long userId) {
        Card card = find(cardId);
        boardAccess.requireWritable(card.getList().getBoardId(), userId, Role.MEMBER);
        return card;
    }

    private Card find(Long cardId) {
        return cards.findById(cardId).orElseThrow(() -> ApiException.notFound("Carte introuvable"));
    }
}
