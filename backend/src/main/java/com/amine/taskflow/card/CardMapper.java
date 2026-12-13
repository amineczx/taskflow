package com.amine.taskflow.card;

import com.amine.taskflow.card.dto.CardDetail;
import com.amine.taskflow.card.dto.CardSummary;
import com.amine.taskflow.checklist.ChecklistItem;
import com.amine.taskflow.label.Label;
import com.amine.taskflow.user.User;
import com.amine.taskflow.user.dto.UserSummary;
import java.util.List;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(uses = com.amine.taskflow.checklist.ChecklistItemMapper.class)
public interface CardMapper {

    @Mapping(target = "listId", source = "card.list.id")
    @Mapping(target = "labelIds", source = "card.labels")
    @Mapping(target = "hasDescription", expression = "java(card.getDescription() != null)")
    @Mapping(target = "checklistTotal", source = "checklistTotal")
    @Mapping(target = "checklistDone", source = "checklistDone")
    @Mapping(target = "commentCount", source = "commentCount")
    CardSummary toSummary(Card card, long checklistTotal, long checklistDone, long commentCount);

    @Mapping(target = "boardId", source = "card.list.boardId")
    @Mapping(target = "listId", source = "card.list.id")
    @Mapping(target = "labelIds", source = "card.labels")
    @Mapping(target = "checklist", source = "checklist")
    CardDetail toDetail(Card card, List<ChecklistItem> checklist);

    UserSummary toSummary(User user);

    default List<Long> toIds(Set<Label> labels) {
        return labels.stream().map(Label::getId).sorted().toList();
    }
}
