package ru.fa.culturalevents.domain;

import java.time.OffsetDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** JPA-сущность культурного мероприятия с жизненным циклом модерации. */
@Entity
@Table(name = "events")
public class CulturalEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organizer_id", nullable = false)
    private User organizer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private EventStatus status = EventStatus.DRAFT;

    @Column(name = "age_limit", nullable = false)
    private int ageLimit;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "moderation_comment", length = 1000)
    private String moderationComment;

    @Column(name = "moderated_at")
    private OffsetDateTime moderatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "moderated_by")
    private User moderatedBy;

    /** Конструктор для JPA и создания черновика. */
    public CulturalEvent() {
    }

    /**
     * Возвращает идентификатор записи.
     * @return идентификатор записи
     */
    public Long getId() {
        return id;
    }

    /**
     * Возвращает название мероприятия.
     * @return название мероприятия
     */
    public String getTitle() {
        return title;
    }

    /**
     * Устанавливает название мероприятия.
     * @param title новое значение
     */
    public void setTitle(String title) {
        this.title = title;
    }

    /**
     * Возвращает описание.
     * @return описание
     */
    public String getDescription() {
        return description;
    }

    /**
     * Устанавливает описание.
     * @param description новое значение
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Возвращает категорию мероприятия.
     * @return категорию мероприятия
     */
    public Category getCategory() {
        return category;
    }

    /**
     * Устанавливает категорию мероприятия.
     * @param category новое значение
     */
    public void setCategory(Category category) {
        this.category = category;
    }

    /**
     * Возвращает организатора мероприятия.
     * @return организатора мероприятия
     */
    public User getOrganizer() {
        return organizer;
    }

    /**
     * Устанавливает организатора мероприятия.
     * @param organizer новое значение
     */
    public void setOrganizer(User organizer) {
        this.organizer = organizer;
    }

    /**
     * Возвращает текущий статус.
     * @return текущий статус
     */
    public EventStatus getStatus() {
        return status;
    }

    /**
     * Устанавливает текущий статус.
     * @param status новое значение
     */
    public void setStatus(EventStatus status) {
        this.status = status;
    }

    /**
     * Возвращает возрастное ограничение.
     * @return возрастное ограничение
     */
    public int getAgeLimit() {
        return ageLimit;
    }

    /**
     * Устанавливает возрастное ограничение.
     * @param ageLimit новое значение
     */
    public void setAgeLimit(int ageLimit) {
        this.ageLimit = ageLimit;
    }

    /**
     * Возвращает дату и время создания.
     * @return дату и время создания
     */
    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Возвращает дату и время последнего изменения.
     * @return дату и время последнего изменения
     */
    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Возвращает замечание модератора.
     * @return замечание модератора
     */
    public String getModerationComment() {
        return moderationComment;
    }

    /**
     * Устанавливает замечание модератора.
     * @param moderationComment новое значение
     */
    public void setModerationComment(String moderationComment) {
        this.moderationComment = moderationComment;
    }

    /**
     * Возвращает дату и время решения модерации.
     * @return дату и время решения модерации
     */
    public OffsetDateTime getModeratedAt() {
        return moderatedAt;
    }

    /**
     * Устанавливает дату и время решения модерации.
     * @param moderatedAt новое значение
     */
    public void setModeratedAt(OffsetDateTime moderatedAt) {
        this.moderatedAt = moderatedAt;
    }

    /**
     * Возвращает администратора, принявшего решение модерации.
     * @return администратора, принявшего решение модерации
     */
    public User getModeratedBy() {
        return moderatedBy;
    }

    /**
     * Устанавливает администратора, принявшего решение модерации.
     * @param moderatedBy новое значение
     */
    public void setModeratedBy(User moderatedBy) {
        this.moderatedBy = moderatedBy;
    }
}

