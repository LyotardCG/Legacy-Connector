package legacyconnector.vb1_7_3.net.minecraft.src;

/** ModLoaderMP's mod packet: an id of the mod, a mod-defined type and three data arrays. */
public class Packet230ModLoader extends legacyconnector.vb1_7_3.net.minecraft.network.packet.Packet {
    public static final int MAX_DATA_LENGTH = 65535;
    public int modId;
    public int packetType;
    public int[] dataInt = new int[0];
    public float[] dataFloat = new float[0];
    public String[] dataString = new String[0];

    public Packet230ModLoader() {}

    private static int length(java.io.DataInputStream in, String what) throws java.io.IOException {
        int length = in.readInt();
        if (length < 0 || length > MAX_DATA_LENGTH) throw new java.io.IOException(String.format("%s data size of %d is higher than the max (%d).", what, length, MAX_DATA_LENGTH));
        // an entry takes four bytes at least, so the length a peer claims is not reserved before the bytes are there
        if (length * 4L > in.available()) throw new java.io.EOFException();
        return length;
    }

    @Override public void read(java.io.DataInputStream in) throws java.io.IOException {
        modId = in.readInt();
        packetType = in.readInt();
        dataInt = new int[length(in, "Integer")];
        for (int i = 0; i < dataInt.length; i++) dataInt[i] = in.readInt();
        dataFloat = new float[length(in, "Float")];
        for (int i = 0; i < dataFloat.length; i++) dataFloat[i] = in.readFloat();
        dataString = new String[length(in, "String")];
        for (int i = 0; i < dataString.length; i++) {
            int bytes = in.readInt();
            if (bytes < 0 || bytes > MAX_DATA_LENGTH) throw new java.io.IOException(String.format("String length of %d is higher than the max (%d).", bytes, MAX_DATA_LENGTH));
            dataString[i] = new String(in.readNBytes(bytes), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    private static void length(java.io.DataOutputStream out, int length, String what) throws java.io.IOException {
        if (length > MAX_DATA_LENGTH) throw new java.io.IOException(String.format("%s data size of %d is higher than the max (%d).", what, length, MAX_DATA_LENGTH));
        out.writeInt(length);
    }

    /** As the original's, with a string's letters in UTF-8: the original wrote the low byte of each. */
    @Override public void write(java.io.DataOutputStream out) throws java.io.IOException {
        out.writeInt(modId);
        out.writeInt(packetType);
        length(out, dataInt == null ? 0 : dataInt.length, "Integer");
        if (dataInt != null) for (int value : dataInt) out.writeInt(value);
        length(out, dataFloat == null ? 0 : dataFloat.length, "Float");
        if (dataFloat != null) for (float value : dataFloat) out.writeFloat(value);
        length(out, dataString == null ? 0 : dataString.length, "String");
        if (dataString != null) for (String value : dataString) {
            byte[] bytes = value.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            if (bytes.length > MAX_DATA_LENGTH) throw new java.io.IOException(String.format("String length of %d is higher than the max (%d).", bytes.length, MAX_DATA_LENGTH));
            out.writeInt(bytes.length);
            out.write(bytes);
        }
    }
}
