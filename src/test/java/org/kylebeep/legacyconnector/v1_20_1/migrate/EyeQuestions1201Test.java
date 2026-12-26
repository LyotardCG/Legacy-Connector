package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.entity.Pose;
import org.junit.jupiter.api.Test;

/** An entity is not asked for its eye height from inside its own answer; another entity is, and the same one again afterwards. */
class EyeQuestions1201Test {
    @Test
    void anEntityIsAskedOnceAtATime() {
        // equal, but two objects
        String horse = new String("mount"), rider = new String("mount");
        assertTrue(EyeQuestions1201.begin(horse, Pose.STANDING));
        assertFalse(EyeQuestions1201.begin(horse, Pose.STANDING));
        assertTrue(EyeQuestions1201.begin(rider, Pose.STANDING));
        assertFalse(EyeQuestions1201.begin(horse, Pose.STANDING));
        EyeQuestions1201.end();
        assertTrue(EyeQuestions1201.begin(rider, Pose.STANDING));
        EyeQuestions1201.end();
        EyeQuestions1201.end();
        assertTrue(EyeQuestions1201.begin(horse, Pose.STANDING));
        EyeQuestions1201.end();
    }

    /** {@code if (pose == CROUCHING) return getEyeHeight(STANDING) * 0.5F} ended by itself. */
    @Test
    void anotherPoseIsAnotherQuestion() {
        Object mob = new Object();
        assertTrue(EyeQuestions1201.begin(mob, Pose.CROUCHING));
        assertTrue(EyeQuestions1201.begin(mob, Pose.STANDING));
        assertFalse(EyeQuestions1201.begin(mob, Pose.CROUCHING));
        EyeQuestions1201.end();
        assertFalse(EyeQuestions1201.begin(mob, Pose.CROUCHING));
        EyeQuestions1201.end();
        assertTrue(EyeQuestions1201.begin(mob, Pose.CROUCHING));
        EyeQuestions1201.end();
    }
}
