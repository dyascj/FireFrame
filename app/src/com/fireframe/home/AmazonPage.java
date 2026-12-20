package com.fireframe.home;

import java.util.ArrayList;
import java.util.List;

// What a page of Amazon's settings shows. Nearly all of them have the same layout: a title under an icon on the
// left, a list in the middle, and a description of the selected row on the right. Whatever else there is to see
// makes the part it is in, or the whole page, one that FireFrame leaves alone.
final class AmazonPage {
    enum Kind { GRID, LIST, UNKNOWN, OTHER } // UNKNOWN may still be building up; OTHER is something else in front

    static final class Row {
        String title, sub; // sub is the line under the title, or null
        int[] box;
    }

    // A tile of the grid that the settings start with.
    static final class Tile {
        String name;
        int[] box, nameBox;
    }

    // Which parts FireFrame may cover, and whether it explains the selected row in a caption instead.
    static final class Parts {
        boolean title, list, details, caption, grid;
    }

    Kind kind = Kind.UNKNOWN;
    String title, heading, details; // null if they aren't there
    boolean atTop;                  // the list is at its start, where its heading is in sight
    final List<Row> rows = new ArrayList<>();
    final List<Tile> tiles = new ArrayList<>();
    int selected = -1;
    boolean plainRows = true, plainDetails = true; // nothing but the texts above
    int[] titleBox, listBox, selectedBox, detailsBox; // left, top, right, bottom

    private boolean otherText;

    // The keyboard, a panel or another app.
    static AmazonPage other() {
        AmazonPage p = new AmazonPage();
        p.kind = Kind.OTHER;
        return p;
    }

    // Null if there was nothing to read.
    static AmazonPage of(AmazonNode root) {
        if (root == null) return null;
        AmazonPage p = new AmazonPage();
        p.look(root);
        if (p.kind == Kind.GRID) return p.tiles.isEmpty() ? null : p; // the grid comes before its tiles
        p.kind = p.listBox != null && p.titleBox != null && !p.otherText ? Kind.LIST : Kind.UNKNOWN;
        return p;
    }

    private void look(AmazonNode n) {
        if (n.id.equals("settings_grid_container")) {
            kind = Kind.GRID;
            for (AmazonNode c : n.children) tile(c);
            return;
        }
        if (n.id.equals("list") && listBox == null) {
            list(n);
            return;
        }
        if (n.id.equals("detail_fragment") || n.id.equals("details_layout")) {
            details(n);
            return;
        }
        if (n.id.equals("selector")) selectedBox = n.box();
        if (n.id.equals("left_pane_title")) {
            title = n.text;
            titleBox = n.box();
        } else if (n.visible && !n.text.isEmpty()) {
            otherText = true;
        }
        for (AmazonNode c : n.children) look(c);
    }

    // A tile can have more texts than its name, such as a number of notifications. Its description ends with the name.
    private void tile(AmazonNode tile) {
        List<AmazonNode> texts = new ArrayList<>();
        texts(tile, texts);
        if (texts.isEmpty()) return;
        AmazonNode name = texts.get(0);
        for (AmazonNode n : texts) if (tile.description.endsWith(n.text)) name = n;
        Tile t = new Tile();
        t.name = name.text;
        t.box = tile.box();
        t.nameBox = name.box();
        tiles.add(t);
    }

    private static void texts(AmazonNode n, List<AmazonNode> found) {
        if (!n.text.isEmpty()) found.add(n);
        for (AmazonNode c : n.children) texts(c, found);
    }

    // No row follows below the last one: there is room for more under it.
    boolean atEnd() {
        if (rows.isEmpty()) return false;
        int[] last = rows.get(rows.size() - 1).box;
        return last[3] + (last[3] - last[1]) / 2 < listBox[3];
    }

    private void list(AmazonNode n) {
        listBox = n.box();
        heading = n.description.isEmpty() ? null : n.description;
        atTop = !n.canScrollBack;
        for (AmazonNode c : n.children) {
            Row r = new Row();
            r.box = c.box();
            boolean focused = row(c, r);
            if (r.title == null) continue;
            if (focused) selected = rows.size();
            rows.add(r);
        }
    }

    // Fills in the row. True if it's the selected one.
    private boolean row(AmazonNode n, Row r) {
        boolean focused = n.focused;
        boolean title = n.id.equals("action_title"), sub = n.id.equals("action_description") || n.id.equals("action_switch");
        if (title) {
            r.title = n.text;
        } else if (n.visible && sub) {
            if (!n.text.isEmpty() && r.sub != null) plainRows = false; // the copy has room for one
            if (!n.text.isEmpty()) r.sub = n.text;
        } else if (n.visible && (!n.text.isEmpty() || isControl(n))) {
            plainRows = false;
        }
        for (AmazonNode c : n.children) focused |= row(c, r);
        return focused;
    }

    private void details(AmazonNode n) {
        if (n.id.equals("details_text")) {
            if (!n.text.isEmpty()) details = n.text;
            detailsBox = n.box();
        } else if (n.visible && (!n.text.isEmpty() || isControl(n))) {
            plainDetails = false;
        }
        for (AmazonNode c : n.children) details(c);
    }

    private static boolean isControl(AmazonNode n) {
        return n.cls.matches(".*(Image|Switch|SeekBar|Progress|CheckBox|Radio|EditText).*");
    }

    Parts parts(AmazonTexts texts) {
        Parts p = new Parts();
        if (kind == Kind.GRID) {
            p.grid = true;
            for (Tile t : tiles) p.grid &= texts.find(t.name) != null;
        }
        if (kind != Kind.LIST) return p;
        int known = 0;
        for (Row r : rows) if (texts.find(r.title) != null) known++;
        p.title = texts.find(title) != null;
        p.list = heading != null && plainRows && selected >= 0 && known * 2 >= rows.size();
        p.details = plainDetails && texts.find(details) != null;
        p.caption = !p.list && selected >= 0 && texts.find(rows.get(selected).title) != null;
        return p;
    }
}
