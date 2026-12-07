package ma.enset.transfer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static ma.enset.transfer.TransferMessages.*;

class TransferTest {
    private final UUID id = UUID.randomUUID();
    private final UUID beneficiary = UUID.randomUUID();
    private final Instant date = Instant.parse("2026-12-07T08:00:00Z");
    private final String rib = "123456789012345678901234";
    private final AggregateTestFixture<Transfer> fixture = new AggregateTestFixture<>(Transfer.class);

    @Test
    void createsTransfer() {
        fixture.givenNoPriorActivity().when(create("100.01"))
            .expectSuccessfulHandlerExecution().expectEvents(created());
    }

    @ParameterizedTest
    @ValueSource(strings = {"100", "10000.01"})
    void rejectsInvalidAmounts(String amount) {
        fixture.givenNoPriorActivity().when(create(amount))
            .expectException(IllegalArgumentException.class).expectNoEvents();
    }

    @ParameterizedTest
    @EnumSource(value = TransferStatus.class, names = {"PENDING"}, mode = EnumSource.Mode.EXCLUDE)
    void allowsTerminalTransitionFromPending(TransferStatus status) {
        fixture.given(created()).when(new ChangeStatus(id, status))
            .expectSuccessfulHandlerExecution().expectEvents(new StatusChanged(id, status));
    }

    @Test
    void rejectsTransitionFromTerminalState() {
        fixture.given(created(), new StatusChanged(id, TransferStatus.EXECUTED))
            .when(new ChangeStatus(id, TransferStatus.CANCELED))
            .expectException(IllegalStateException.class).expectNoEvents();
    }

    private CreateTransfer create(String amount) {
        return new CreateTransfer(id, beneficiary, rib, new BigDecimal(amount), "Test", date, TransferType.NORMAL);
    }

    private TransferCreated created() {
        return new TransferCreated(id, beneficiary, rib, new BigDecimal("100.01"), "Test", date, TransferType.NORMAL);
    }
}
