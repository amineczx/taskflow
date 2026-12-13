package com.amine.taskflow.list;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "board_lists")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BoardList {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long boardId;

    @Setter
    @Column(nullable = false)
    private String title;

    @Setter
    @Column(nullable = false, precision = 38, scale = 18)
    private BigDecimal position;

    @CreationTimestamp
    private Instant createdAt;

    public BoardList(Long boardId, String title, BigDecimal position) {
        this.boardId = boardId;
        this.title = title;
        this.position = position;
    }
}
