package poly.library.ui.core;

import poly.library.ui.theme.ColorRole;

public class DeleteButton extends AppButton {

    public DeleteButton() {
        this("Xóa");
    }

    public DeleteButton(String text) {
        super(text);
    }

    @Override
    protected ColorRole backgroundRole() {
        return ColorRole.BUTTON_DELETE_BG;
    }
}
