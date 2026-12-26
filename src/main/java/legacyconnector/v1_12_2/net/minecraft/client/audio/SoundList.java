package legacyconnector.v1_12_2.net.minecraft.client.audio;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.SoundCategory;

/**
 * One sound event as sounds.json lists it. 1.12.2 made it whole from {@link Sound}s; 1.8.9 filled an empty one with {@link SoundEntry}s and
 * gave it a category, which 1.9 moved to the sound that is played. Both forms are here.
 */
public class SoundList {
    private final List<Sound> sounds;
    private final List<SoundEntry> soundList = new ArrayList<>();
    private boolean replaceExisting;
    private final String subtitle;
    private SoundCategory category;

    /** 1.8.9's: an empty list to fill. */
    public SoundList() {
        this(new ArrayList<>(), false, null);
    }

    public SoundList(List<Sound> soundsIn, boolean replaceIn, String subtitleIn) {
        this.sounds = soundsIn;
        this.replaceExisting = replaceIn;
        this.subtitle = subtitleIn;
    }

    public List<Sound> getSounds() {
        return sounds;
    }

    public boolean canReplaceExisting() {
        return replaceExisting;
    }

    public String getSubtitle() {
        return subtitle;
    }

    /** 1.8.9's entries (to add to). */
    public List<SoundEntry> getSoundList() {
        return soundList;
    }

    public void setReplaceExisting(boolean replace) {
        this.replaceExisting = replace;
    }

    public SoundCategory getSoundCategory() {
        return category;
    }

    public void setSoundCategory(SoundCategory categoryIn) {
        this.category = categoryIn;
    }

    /** The sounds of both forms; an entry whose name has no domain takes {@code domain}, its event's. */
    List<Sound> mcc$sounds(String domain) {
        List<Sound> out = new ArrayList<>(sounds);
        for (SoundEntry entry : soundList) {
            String name = entry.getSoundEntryName();
            ResourceLocation id = new ResourceLocation(name);
            out.add(new Sound((name.contains(":") ? id.getNamespace() : domain) + ":" + id.getPath(), entry.getSoundEntryVolume(), entry.getSoundEntryPitch(),
                    entry.getSoundEntryWeight(), entry.getSoundEntryType() == SoundEntry.Type.SOUND_EVENT ? Sound.Type.SOUND_EVENT : Sound.Type.FILE,
                    entry.isStreaming()));
        }
        return out;
    }

    /** 1.8.9's entry: a sound file or another event, by name. */
    public static class SoundEntry {
        private String name;
        private float volume = 1.0F;
        private float pitch = 1.0F;
        private int weight = 1;
        private Type type = Type.FILE;
        private boolean streaming;

        public String getSoundEntryName() {
            return name;
        }

        public void setSoundEntryName(String nameIn) {
            this.name = nameIn;
        }

        public float getSoundEntryVolume() {
            return volume;
        }

        public void setSoundEntryVolume(float volumeIn) {
            this.volume = volumeIn;
        }

        public float getSoundEntryPitch() {
            return pitch;
        }

        public void setSoundEntryPitch(float pitchIn) {
            this.pitch = pitchIn;
        }

        public int getSoundEntryWeight() {
            return weight;
        }

        public void setSoundEntryWeight(int weightIn) {
            this.weight = weightIn;
        }

        public Type getSoundEntryType() {
            return type;
        }

        public void setSoundEntryType(Type typeIn) {
            this.type = typeIn;
        }

        public boolean isStreaming() {
            return streaming;
        }

        public void setStreaming(boolean streamingIn) {
            this.streaming = streamingIn;
        }

        public enum Type {
            FILE("file"),
            SOUND_EVENT("event");

            private final String name;

            Type(String name) {
                this.name = name;
            }

            public static Type getType(String name) {
                for (Type t : values()) if (t.name.equals(name)) return t;
                return null;
            }
        }
    }
}
