package com.amine.taskflow.list.dto;

import java.math.BigDecimal;

public record ListResponse(Long id, Long boardId, String title, BigDecimal position) {
}
