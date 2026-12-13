package com.amine.taskflow.checklist;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "checklist_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChecklistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long cardId;

    @Setter
    @Column(nullable = false)
    private String text;

    @Setter
    private boolean done;

    @Column(nullable = false, precision = 38, scale = 18)
    private BigDecimal position;

    public ChecklistItem(Long cardId, String text, BigDecimal position) {
        this.cardId = cardId;
        this.text = text;
        this.position = position;
    }
}
