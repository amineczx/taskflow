package com.amine.taskflow.board.dto;

import com.amine.taskflow.card.dto.CardSummary;
import com.amine.taskflow.label.dto.LabelResponse;
import com.amine.taskflow.member.Role;
import com.amine.taskflow.user.dto.UserSummary;
import java.math.BigDecimal;
import java.util.List;

/** Everything the Kanban view shows, in one request; {@code role} is that of the caller. */
public record BoardDetailResponse(BoardResponse board, Role role, List<Column> lists, List<LabelResponse> labels,
        List<UserSummary> members) {

    public record Column(Long id, String title, BigDecimal position, List<CardSummary> cards) {
    }
}
