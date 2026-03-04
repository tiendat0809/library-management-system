package poly.library.ui.core;

import poly.library.ui.theme.ColorRole;

public class PrimaryButton extends AppButton {

    public PrimaryButton() {
        this("OK");
    }

    public PrimaryButton(String text) {
        super(text);
    }

    @Override
    protected ColorRole backgroundRole() {
        return ColorRole.PRIMARY;
    }

    @Override
    protected ColorRole foregroundRole() {
        return ColorRole.ON_PRIMARY;
    }
}
