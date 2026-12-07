package ma.enset.beneficiary;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import java.util.UUID;

@Entity
public class BeneficiaryView {
    @Id
    private UUID id;
    private String lastName;
    private String firstName;
    private String rib;
    @Enumerated(EnumType.STRING)
    private PersonType type;

    protected BeneficiaryView() {}

    BeneficiaryView(BeneficiaryCreated event) {
        id = event.id();
        lastName = event.lastName();
        firstName = event.firstName();
        rib = event.rib();
        type = event.type();
    }

    public UUID getId() { return id; }
    public String getLastName() { return lastName; }
    public String getFirstName() { return firstName; }
    public String getRib() { return rib; }
    public PersonType getType() { return type; }
}
