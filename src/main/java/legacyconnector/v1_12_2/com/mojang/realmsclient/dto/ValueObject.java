package legacyconnector.v1_12_2.com.mojang.realmsclient.dto;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/** A Realms data object; as text it shows its public fields. */
public abstract class ValueObject {
    @Override
    public String toString() {
        StringBuilder text = new StringBuilder("{");
        for (Field f : getClass().getFields()) {
            if (Modifier.isStatic(f.getModifiers())) continue;
            try {
                text.append(f.getName()).append('=').append(f.get(this)).append(' ');
            } catch (IllegalAccessException e) {
                // not shown
            }
        }
        text.setCharAt(text.length() - 1, '}');
        return text.toString();
    }
}
