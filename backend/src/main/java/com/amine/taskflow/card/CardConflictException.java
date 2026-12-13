package com.amine.taskflow.card;

import com.amine.taskflow.card.dto.CardDetail;
import com.amine.taskflow.common.exception.ApiException;
import java.util.Map;

/** 409 with the current state of the card, so the client can show it without another request. */
public class CardConflictException extends ApiException {

    public CardConflictException(CardDetail current) {
        super("Cette carte a été modifiée entre-temps", Map.of("current", current));
    }
}
