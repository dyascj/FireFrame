package com.fireframe.home;

import java.util.List;

// A view of Amazon's settings as the accessibility service sees it, copied so that the rest needs no Android.
final class AmazonNode {
    final String id; // without the package: the same layout comes in several of Amazon's apps
    final String cls, text, description; // "" for none
    final int left, top, right, bottom;
    final boolean focused, visible, canScrollBack;
    final List<AmazonNode> children;

    AmazonNode(String id, String cls, String text, String description, int left, int top, int right, int bottom,
            boolean focused, boolean visible, boolean canScrollBack, List<AmazonNode> children) {
        this.id = id;
        this.cls = cls;
        this.text = text;
        this.description = description;
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.focused = focused;
        this.visible = visible;
        this.canScrollBack = canScrollBack;
        this.children = children;
    }

    int[] box() { return new int[] {left, top, right, bottom}; }
}
