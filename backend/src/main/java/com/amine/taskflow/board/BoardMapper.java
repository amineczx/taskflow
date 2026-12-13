package com.amine.taskflow.board;

import com.amine.taskflow.board.dto.BoardResponse;
import org.mapstruct.Mapper;

@Mapper
public interface BoardMapper {

    BoardResponse toResponse(Board board);
}
