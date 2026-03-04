package poly.library.ui.core;

import poly.library.ui.theme.ColorRole;

public class AddButton extends AppButton {

    public AddButton() {
        this("Thêm");
    }

    public AddButton(String text) {
        super(text);
    }

    @Override
    protected ColorRole backgroundRole() {
        return ColorRole.BUTTON_ADD_BG;
    }
}
