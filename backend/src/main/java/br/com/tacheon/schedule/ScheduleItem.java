package br.com.tacheon.schedule;

import br.com.tacheon.shared.persistence.BaseEntity;
import br.com.tacheon.wedding.Wedding;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Getter
@Entity
@Table(name = "schedule_items")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ScheduleItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Wedding wedding;

    private LocalTime startsAt;
    private String title;
    private String description;

    public ScheduleItem(Wedding wedding, LocalTime startsAt, String title, String description) {
        this.wedding = wedding;
        update(startsAt, title, description);
    }

    public final void update(LocalTime newStartsAt, String newTitle, String newDescription) {
        this.startsAt = newStartsAt;
        this.title = newTitle;
        this.description = newDescription;
    }
}
