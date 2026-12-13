package com.amine.taskflow.card;

import com.amine.taskflow.label.Label;
import com.amine.taskflow.list.BoardList;
import com.amine.taskflow.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.OptimisticLock;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * The version protects what a person edits (title, description, due date, assignee). Moving a card or
 * toggling a label does not bump it, so dragging a card never invalidates someone else's open form;
 * {@code @DynamicUpdate} keeps those writes from overwriting the other columns.
 */
@Entity
@Table(name = "cards")
@DynamicUpdate
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Card {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @OptimisticLock(excluded = true)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "list_id")
    private BoardList list;

    @Setter
    @Column(nullable = false)
    private String title;

    @Setter
    private String description;

    @Setter
    @OptimisticLock(excluded = true)
    @Column(nullable = false, precision = 38, scale = 18)
    private BigDecimal position;

    private Instant dueDate;

    /** Set once the "due soon" notification has been sent. */
    @Setter
    @OptimisticLock(excluded = true)
    private Instant dueReminderSentAt;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private User assignee;

    @Setter
    private boolean archived;

    @Version
    private long version;

    @OptimisticLock(excluded = true)
    @ManyToMany
    @JoinTable(name = "card_labels", joinColumns = @JoinColumn(name = "card_id"),
            inverseJoinColumns = @JoinColumn(name = "label_id"))
    private Set<Label> labels = new LinkedHashSet<>();

    @CreationTimestamp
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    public Card(BoardList list, String title, BigDecimal position) {
        this.list = list;
        this.title = title;
        this.position = position;
    }

    /** A new due date deserves a new reminder. */
    public void setDueDate(Instant dueDate) {
        if (!Objects.equals(this.dueDate, dueDate)) {
            this.dueDate = dueDate;
            this.dueReminderSentAt = null;
        }
    }
}
