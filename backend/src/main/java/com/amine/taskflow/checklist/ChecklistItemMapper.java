package com.amine.taskflow.checklist;

import com.amine.taskflow.checklist.dto.ChecklistItemResponse;
import org.mapstruct.Mapper;

@Mapper
public interface ChecklistItemMapper {

    ChecklistItemResponse toResponse(ChecklistItem item);
}
