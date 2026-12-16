package br.com.tacheon.guest;

import br.com.tacheon.shared.persistence.BaseEntity;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "guests")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Guest extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Family family;

    private int position;
    private String name;

    @Enumerated(EnumType.STRING)
    private AgeGroup ageGroup;

    @Embedded
    private Rsvp rsvp = Rsvp.pending();

    Guest(Family family) {
        this.family = family;
    }

    void update(int newPosition, String newName, AgeGroup newAgeGroup) {
        this.position = newPosition;
        this.name = newName;
        this.ageGroup = newAgeGroup;
    }

    public void answer(Rsvp answer) {
        this.rsvp = answer;
    }
}
