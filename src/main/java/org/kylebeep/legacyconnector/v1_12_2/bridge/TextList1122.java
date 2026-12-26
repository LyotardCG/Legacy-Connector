package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.AbstractCollection;
import java.util.Collection;
import java.util.Iterator;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import net.minecraft.network.chat.MutableComponent;

/** Texts of the modern game as 1.12.2's: what a mod adds or takes out is added or taken out there. */
public final class TextList1122 extends AbstractCollection<ITextComponent> {
    private final Collection<MutableComponent> modern;

    public TextList1122(Collection<MutableComponent> modern) {
        this.modern = modern;
    }

    @Override
    public boolean add(ITextComponent text) {
        return modern.add(text.mcc$modern());
    }

    /** By the modern form: a text there and back may be made of other pieces. */
    @Override
    public boolean contains(Object text) {
        return text instanceof ITextComponent t && modern.contains(t.mcc$modern());
    }

    @Override
    public boolean remove(Object text) {
        return text instanceof ITextComponent t && modern.remove(t.mcc$modern());
    }

    @Override
    public int size() {
        return modern.size();
    }

    @Override
    public Iterator<ITextComponent> iterator() {
        Iterator<MutableComponent> all = modern.iterator();
        return new Iterator<>() {
            @Override
            public boolean hasNext() {
                return all.hasNext();
            }

            @Override
            public ITextComponent next() {
                return Texts1122.legacy(all.next());
            }

            @Override
            public void remove() {
                all.remove();
            }
        };
    }
}
