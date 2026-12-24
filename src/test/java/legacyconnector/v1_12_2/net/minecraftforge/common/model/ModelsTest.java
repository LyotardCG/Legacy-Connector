package legacyconnector.v1_12_2.net.minecraftforge.common.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import org.junit.jupiter.api.Test;

class ModelsTest {
    @Test
    void aHiddenPartGivesItsPathBack() {
        IModelPart part = Models.getHiddenModelPart(ImmutableList.of("shield", "rim"));
        assertNotNull(part, "an OBJ model wraps the part in Optional.of");
        assertEquals(ImmutableList.of("shield", "rim"), Lists.newArrayList(Models.getParts(part)));
    }

    @Test
    void anyOtherPartHasNoPath() {
        assertFalse(Models.getParts(new IModelPart() {}).hasNext());
        assertFalse(Models.getParts(null).hasNext());
    }
}
