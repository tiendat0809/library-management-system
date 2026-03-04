package poly.library.ui.main;

public final class AppContext {

    private static MainFrame mainFrame;

    private AppContext() {}

    public static MainFrame getMainFrame() {
        return mainFrame;
    }

    public static void setMainFrame(MainFrame frame) {
        mainFrame = frame;
    }
}
