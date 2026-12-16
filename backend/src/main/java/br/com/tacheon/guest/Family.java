package br.com.tacheon.guest;

import br.com.tacheon.shared.crypto.EncryptedStringConverter;
import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import br.com.tacheon.shared.persistence.BaseEntity;
import br.com.tacheon.wedding.Wedding;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Grupo que recebe um único convite. Controla a lista de convidados dela. */
@Getter
@Entity
@Table(name = "families")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Family extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Wedding wedding;

    private String name;

    @Convert(converter = EncryptedStringConverter.class)
    private String contactEmail;

    @Convert(converter = EncryptedStringConverter.class)
    private String contactPhone;

    @OrderBy("position")
    @OneToMany(mappedBy = "family", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Guest> guests = new ArrayList<>();

    public Family(Wedding wedding) {
        this.wedding = wedding;
    }

    public void update(String newName, String newContactEmail, String newContactPhone) {
        this.name = newName;
        this.contactEmail = newContactEmail;
        this.contactPhone = newContactPhone;
    }

    /** Sincroniza a lista: atualiza quem tem id, cria quem não tem e remove quem ficou de fora. */
    public void replaceGuests(List<GuestData> newGuests) {
        Map<UUID, Guest> currentById = guests.stream()
                .filter(guest -> guest.getId() != null)
                .collect(Collectors.toMap(Guest::getId, Function.identity()));
        List<Guest> updated = new ArrayList<>();
        for (GuestData data : newGuests) {
            Guest guest = data.id() == null ? new Guest(this) : currentById.remove(data.id());
            if (guest == null) {
                throw new BusinessException(ErrorCode.INVALID_GUESTS); // id repetido ou de outra família
            }
            guest.update(updated.size(), data.name(), data.ageGroup());
            updated.add(guest);
        }
        guests.removeAll(currentById.values());
        updated.stream().filter(guest -> guest.getId() == null).forEach(guests::add);
    }
}
