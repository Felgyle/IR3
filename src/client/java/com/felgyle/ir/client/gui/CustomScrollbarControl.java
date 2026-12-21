package com.felgyle.ir.client.gui;

/**
 * Allows custom screens (such as LetterEditScreen) to hide the default vanilla black/gray
 * scrollbar on an AbstractScrollArea and render a themed scrollbar instead.
 */
public interface CustomScrollbarControl {
	void ir$setHideDefaultScrollbar(boolean hide);
}
