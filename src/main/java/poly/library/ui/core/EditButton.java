package poly.library.ui.core;

import poly.library.ui.theme.ColorRole;

public class EditButton extends AppButton {

    public EditButton() {
        this("Sửa");
    }

    public EditButton(String text) {
        super(text);
    }

    @Override
    protected ColorRole backgroundRole() {
        return ColorRole.BUTTON_EDIT_BG;
    }
}
