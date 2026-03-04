package poly.library.ui.main;

import javax.swing.tree.DefaultMutableTreeNode;

public class NavNode extends DefaultMutableTreeNode {
    public final String id;
    public final String label;
    public final String action; // router key (null nếu chỉ là nhóm)

    public NavNode(String id, String label) {
        this(id, label, null);
    }

    public NavNode(String id, String label, String action) {
        super(label);
        this.id = id;
        this.label = label;
        this.action = action;
    }

    @Override public String toString() {
        return label;
    }
}
