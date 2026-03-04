package poly.library.ui.main;

import javax.swing.*;
import java.awt.*;
import java.util.*;

public class ContentRouter {
    private final JPanel content = new JPanel(new CardLayout());
    private final Map<String, JComponent> registry = new LinkedHashMap<>();

    public JPanel getContentPanel(){ return content; }

    public void register(String key, JComponent panel){
        registry.put(key, panel);
        content.add(panel, key);
    }

    public void show(String key){
        CardLayout cl = (CardLayout) content.getLayout();
        cl.show(content, key);
    }
}
