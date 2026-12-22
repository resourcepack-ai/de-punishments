package ai.resourcepack.punishments.core;

import ai.resourcepack.common.text.MessagesAudit;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MsgTest {

    @Test
    void theCodeAndMessagesYmlAgree() throws Exception {
        assertEquals(List.of(), MessagesAudit.of(Path.of("src/main/java"))
                .within("console")
                .built("types.", "broadcast.", "done.", "durations.", "usage.", "descriptions.", "history.status-")
                .keysOnly()
                .problems());
    }
}
