package com.amine.taskflow.list;

import com.amine.taskflow.list.dto.ListResponse;
import org.mapstruct.Mapper;

@Mapper
public interface BoardListMapper {

    ListResponse toResponse(BoardList list);
}
