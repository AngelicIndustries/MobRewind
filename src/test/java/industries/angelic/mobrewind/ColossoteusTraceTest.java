package industries.angelic.mobrewind;

import static org.junit.Assert.*;

import org.junit.Test;

import industries.angelic.mobrewind.common.entity.ColossoteusTrace;

public class ColossoteusTraceTest {

    @Test
    public void configuredIdentityOnlySelectsThatExistingEntity() {
        String id = "00112233-4455-6677-8899-aabbccddeeff";
        assertTrue(ColossoteusTrace.matchesUuid(id, id));
        assertFalse(ColossoteusTrace.matchesUuid(id, ""));
        assertFalse(ColossoteusTrace.matchesUuid(id, null));
        assertFalse(ColossoteusTrace.matchesUuid("other", id));
    }

    @Test
    public void onlyTheExactSessionNameOptsIntoDiagnostics() {
        assertTrue(ColossoteusTrace.matches("ColossTrace"));
        assertFalse(ColossoteusTrace.matches(null));
        assertFalse(ColossoteusTrace.matches(""));
        assertFalse(ColossoteusTrace.matches("Colossoteus"));
        assertFalse(ColossoteusTrace.matches("colosstrace"));
        assertFalse(ColossoteusTrace.matches("ColossTrace2"));
    }
}
