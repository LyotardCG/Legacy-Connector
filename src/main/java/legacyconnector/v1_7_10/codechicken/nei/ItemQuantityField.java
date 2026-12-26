package legacyconnector.v1_7_10.codechicken.nei;

/** NEI's item quantity field: how many items its item panel hands out (0: a whole stack). */
public class ItemQuantityField extends TextField {
    public ItemQuantityField(String ident) {
        super(ident);
        centered = true;
    }

    @Override
    public boolean isValid(String string) {
        if (string.isEmpty()) return true;
        try {
            return Integer.parseInt(string) >= 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public int intValue() {
        return intValue(text());
    }

    /** The number, 0 for a text that is none. */
    public int intValue(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Override
    public void loseFocus() {
        setText(Integer.toString(NEIClientConfig.getItemQuantity()));
    }

    @Override
    public void onTextChange(String oldText) {
        if (intValue(oldText) != intValue()) NEIClientUtils.setItemQuantity(intValue());
    }
}
