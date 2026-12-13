package com.amine.taskflow.label;

import com.amine.taskflow.label.dto.LabelResponse;
import org.mapstruct.Mapper;

@Mapper
public interface LabelMapper {

    LabelResponse toResponse(Label label);
}
