package poly.library.ui.core;

import poly.library.ui.theme.ColorRole;

public class SecondaryButton extends AppButton {

    public SecondaryButton() {
        this("Hủy");
    }

    public SecondaryButton(String text) {
        super(text);
    }

    @Override
    protected ColorRole backgroundRole() {
        return ColorRole.SURFACE_VARIANT;
    }

    @Override
    protected ColorRole foregroundRole() {
        return ColorRole.ON_SURFACE_VARIANT;
    }
}
