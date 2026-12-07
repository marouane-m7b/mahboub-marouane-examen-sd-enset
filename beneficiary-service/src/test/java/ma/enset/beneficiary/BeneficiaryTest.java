package ma.enset.beneficiary;

import java.util.UUID;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;

class BeneficiaryTest {
    private final UUID id = UUID.randomUUID();

    @Test
    void validRibCreatesBeneficiary() {
        String rib = "123456789012345678901234";
        new AggregateTestFixture<>(Beneficiary.class).givenNoPriorActivity()
            .when(new CreateBeneficiary(id, "Alami", "Sara", rib, PersonType.PHYSIQUE))
            .expectSuccessfulHandlerExecution()
            .expectEvents(new BeneficiaryCreated(id, "Alami", "Sara", rib, PersonType.PHYSIQUE));
    }

    @Test
    void invalidRibIsRejected() {
        new AggregateTestFixture<>(Beneficiary.class).givenNoPriorActivity()
            .when(new CreateBeneficiary(id, "Alami", "Sara", "ABC123", PersonType.PHYSIQUE))
            .expectException(IllegalArgumentException.class)
            .expectNoEvents();
    }
}
